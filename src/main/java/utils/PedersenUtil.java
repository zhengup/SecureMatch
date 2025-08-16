package utils;

import common.ECPoint;
import common.Report;

import java.math.BigInteger;
import java.security.SecureRandom;
import java.util.*;



/**
 * Pedersen秘密共享工具类
 */
public class PedersenUtil {

    public static final int THRESHOLD = 2;
    // 使用secp256k1椭圆曲线参数（简化版）
    public static final BigInteger P = new BigInteger("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEFFFFFC2F", 16);
    public static final BigInteger N = new BigInteger("FFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFEBAAEDCE6AF48A03BBFD25E8CD0364141", 16);
    public static final BigInteger A = BigInteger.ZERO;
    public static final BigInteger B = BigInteger.valueOf(7);

    // 生成元G和H
    public static final ECPoint G = new ECPoint(
            new BigInteger("79BE667EF9DCBBAC55A06295CE870B07029BFCDB2DCE28D959F2815B16F81798", 16),
            new BigInteger("483ADA7726A3C4655DA4FBFC0E1108A8FD17B448A68554199C47D08FFB10D4B8", 16)
    );

    public static final ECPoint H = new ECPoint(
            new BigInteger("50929B74C1A04954B78B4B6035E97A5E078A5A0F28EC96D547BFEE9ACE803AC0", 16),
            new BigInteger("31D3C6863973926E049E637CB1B5F40A36DAC28AF1766968C30C2313F3A38904", 16)
    );

    private static final SecureRandom random = new SecureRandom();

    /**
     * 椭圆曲线点加法
     */
    public static ECPoint pointAdd(ECPoint P1, ECPoint P2) {
        // 处理无穷远点
        if (P1.isIdentity) return P2;
        if (P2.isIdentity) return P1;

        BigInteger x1 = P1.x, y1 = P1.y;
        BigInteger x2 = P2.x, y2 = P2.y;

        // 如果是同一个点，执行点倍加
        if (x1.equals(x2)) {
            if (y1.equals(y2)) {
                return pointDouble(P1);
            } else {
                return new ECPoint(); // 返回无穷远点
            }
        }

        // 一般情况的点加法
        BigInteger slope = y2.subtract(y1).multiply(x2.subtract(x1).modInverse(P)).mod(P);
        BigInteger x3 = slope.multiply(slope).subtract(x1).subtract(x2).mod(P);
        BigInteger y3 = slope.multiply(x1.subtract(x3)).subtract(y1).mod(P);

        return new ECPoint(x3, y3);
    }

    /**
     * 椭圆曲线点倍加
     */
    public static ECPoint pointDouble(ECPoint point) {
        if (point.isIdentity) return point;

        BigInteger x = point.x, y = point.y;

        // 计算切线斜率: slope = (3x² + a) / (2y)
        BigInteger numerator = x.multiply(x).multiply(BigInteger.valueOf(3)).add(A);
        BigInteger denominator = y.multiply(BigInteger.valueOf(2));
        BigInteger slope = numerator.multiply(denominator.modInverse(P)).mod(P);

        BigInteger x3 = slope.multiply(slope).subtract(x.multiply(BigInteger.valueOf(2))).mod(P);
        BigInteger y3 = slope.multiply(x.subtract(x3)).subtract(y).mod(P);

        return new ECPoint(x3, y3);
    }

    /**
     * 椭圆曲线标量乘法 (使用二进制方法)
     */
    public static ECPoint scalarMultiply(BigInteger k, ECPoint point) {
        if (k.equals(BigInteger.ZERO) || point.isIdentity) {
            return new ECPoint(); // 返回无穷远点
        }

        if (k.equals(BigInteger.ONE)) {
            return point;
        }

        ECPoint result = new ECPoint(); // 无穷远点
        ECPoint addend = point;

        while (!k.equals(BigInteger.ZERO)) {
            if (k.testBit(0)) { // 如果k的最低位是1
                result = pointAdd(result, addend);
            }
            addend = pointDouble(addend);
            k = k.shiftRight(1);
        }

        return result;
    }

    /**
     * 生成Pedersen承诺: C = aG + bH
     */
//    public static PedersenCommitment commit(BigInteger secret) {
//        // 生成随机盲化因子
//        BigInteger blinding = new BigInteger(N.bitLength(), random).mod(N);
//
//        // 计算承诺: C = secret * G + blinding * H
//        ECPoint secretPart = scalarMultiply(secret, G);
//        ECPoint blindingPart = scalarMultiply(blinding, H);
//        ECPoint commitment = pointAdd(secretPart, blindingPart);
//
//        return new PedersenCommitment(commitment, secret, blinding);
//    }

    /**
     * 验证承诺
     */
    public static boolean verifyCommitment(BigInteger share, ECPoint commitment, BigInteger r) {
        ECPoint secretPart = scalarMultiply(share, G);
        ECPoint blindingPart = scalarMultiply(r, H);
        ECPoint computedCommitment = pointAdd(secretPart, blindingPart);

        return computedCommitment.equals(commitment);
    }

    /**
     * 生成Pedersen秘密共享,并且填充到Report
     */
    public static List<Report> generateShares(BigInteger secret, int threshold, int numShares) {
        // 1. 生成秘密多项式的系数
        List<BigInteger> secretCoeffs = new ArrayList<>();
        secretCoeffs.add(secret); // 常数项是秘密

        for (int i = 1; i < threshold; i++) {
            secretCoeffs.add(new BigInteger(N.bitLength(), random).mod(N));
        }

        // 2. 生成盲化多项式的系数
        List<BigInteger> blindingCoeffs = new ArrayList<>();
        for (int i = 0; i < threshold; i++) {
            blindingCoeffs.add(new BigInteger(N.bitLength(), random).mod(N));
        }

        // 3. 计算承诺多项式的系数
        List<ECPoint> commitmentCoeffs = new ArrayList<>();
        for (int i = 0; i < threshold; i++) {
            //si
            ECPoint secretPart = scalarMultiply(secretCoeffs.get(i), G);
            //ri
            ECPoint blindingPart = scalarMultiply(blindingCoeffs.get(i), H);
            commitmentCoeffs.add(pointAdd(secretPart, blindingPart));
        }

        // 4. 生成分片
        List<Report> reports = new ArrayList<>();
        for (int x = 1; x <= numShares; x++) {
            // 计算si
            BigInteger shareValue = evaluatePolynomial(secretCoeffs, BigInteger.valueOf(x));

            // 计算ri
            BigInteger r = evaluatePolynomial(blindingCoeffs, BigInteger.valueOf(x));

            // 计算承诺
            ECPoint commitment = evaluateCommitmentPolynomial(commitmentCoeffs, BigInteger.valueOf(x));

            reports.add(new Report(x, shareValue, r,  commitment));
        }
        return reports;
    }

    /**
     * 生成Pedersen秘密共享,并返回
     */
    public static List<Report> generateShares(BigInteger[] allSecret, String encryptedDetails, int threshold, int numShares) {
        BigInteger hashedIT = allSecret[0];
        BigInteger key = allSecret[1];
        // 1. 生成秘密多项式的系数
        List<BigInteger> secretCoeffs0 = new ArrayList<>();
        List<BigInteger> secretCoeffs1 = new ArrayList<>();
        secretCoeffs0.add(hashedIT); // 常数项是秘密
        secretCoeffs1.add(key);

        for (int i = 1; i < threshold; i++) {
            secretCoeffs0.add(new BigInteger(N.bitLength(), random).mod(N));
            secretCoeffs1.add(new BigInteger(N.bitLength(), random).mod(N));
        }

        // 2. 生成盲化多项式的系数
        List<BigInteger> blindingCoeffs0 = new ArrayList<>();
        List<BigInteger> blindingCoeffs1 = new ArrayList<>();
        for (int i = 0; i < threshold; i++) {
            blindingCoeffs0.add(new BigInteger(N.bitLength(), random).mod(N));
            blindingCoeffs1.add(new BigInteger(N.bitLength(), random).mod(N));
        }

        // 3. 计算承诺多项式的系数
        List<ECPoint> commitmentCoeffs0 = new ArrayList<>();
        List<ECPoint> commitmentCoeffs1 = new ArrayList<>();
        for (int i = 0; i < threshold; i++) {
            //si
            ECPoint secretPart0 = scalarMultiply(secretCoeffs0.get(i), G);
            ECPoint secretPart1 = scalarMultiply(secretCoeffs1.get(i), G);
            //ri
            ECPoint blindingPart0 = scalarMultiply(blindingCoeffs0.get(i), H);
            ECPoint blindingPart1 = scalarMultiply(blindingCoeffs1.get(i), H);

            commitmentCoeffs0.add(pointAdd(secretPart0, blindingPart0));
            commitmentCoeffs1.add(pointAdd(secretPart1, blindingPart1));
        }

        // 4. 生成分片
        List<Report> reports = new ArrayList<>();
        for (int x = 1; x <= numShares; x++) {
            // 计算si
            BigInteger shareValue0 = evaluatePolynomial(secretCoeffs0, BigInteger.valueOf(x));
            BigInteger shareValue1 = evaluatePolynomial(secretCoeffs1, BigInteger.valueOf(x));

            // 计算ri
            BigInteger r0 = evaluatePolynomial(blindingCoeffs0, BigInteger.valueOf(x));
            BigInteger r1 = evaluatePolynomial(blindingCoeffs1, BigInteger.valueOf(x));

            // 计算承诺
            ECPoint commitment0 = evaluateCommitmentPolynomial(commitmentCoeffs0, BigInteger.valueOf(x));
            ECPoint commitment1 = evaluateCommitmentPolynomial(commitmentCoeffs1, BigInteger.valueOf(x));

            reports.add(new Report(x, shareValue0, r0,  commitment0, shareValue1, r1, commitment1, encryptedDetails));
        }
        return reports;




        /**
         * 计算多项式在点x处的值
         */
    private static BigInteger evaluatePolynomial(List<BigInteger> coefficients, BigInteger x) {
        BigInteger result = BigInteger.ZERO;
        BigInteger xPower = BigInteger.ONE;

        for (BigInteger coeff : coefficients) {
            result = result.add(coeff.multiply(xPower)).mod(N);
            xPower = xPower.multiply(x).mod(N);
        }

        return result;
    }

    /**
     * 计算承诺多项式在点x处的值
     */
    private static ECPoint evaluateCommitmentPolynomial(List<ECPoint> coefficients, BigInteger x) {
        ECPoint result = new ECPoint(); // 无穷远点
        BigInteger xPower = BigInteger.ONE;

        for (ECPoint coeff : coefficients) {
            ECPoint term = scalarMultiply(xPower, coeff);
            result = pointAdd(result, term);
            xPower = xPower.multiply(x).mod(N);
        }

        return result;
    }

    /**
     * 验证分片的有效性
     */
    public static boolean verifyShare(Report share, List<ECPoint> commitmentCoeffs) {
        // 计算期望的承诺值
        ECPoint expectedCommitment = evaluateCommitmentPolynomial(commitmentCoeffs, BigInteger.valueOf(share.index));

        // 验证分片的承诺是否正确
        return expectedCommitment.equals(share.commitment);
    }

    /**
     * 重构秘密（使用拉格朗日插值）
     */
    public static BigInteger reconstructSecret(List<Report> shares, int threshold) {
        if (shares.size() < threshold) {
            throw new IllegalArgumentException("分片数量不足，无法重构秘密");
        }

        // 使用前threshold个分片
        List<Report> useShares = shares.subList(0, threshold);

        BigInteger result = BigInteger.ZERO;

        for (int i = 0; i < useShares.size(); i++) {
            Report share = useShares.get(i);
            BigInteger numerator = BigInteger.ONE;
            BigInteger denominator = BigInteger.ONE;

            for (int j = 0; j < useShares.size(); j++) {
                if (i != j) {
                    Report otherShare = useShares.get(j);
                    numerator = numerator.multiply(BigInteger.valueOf(-otherShare.index)).mod(N);
                    denominator = denominator.multiply(
                            BigInteger.valueOf(share.index - otherShare.index)).mod(N);
                }
            }

            // 计算拉格朗日系数
            BigInteger lagrangeCoeff = numerator.multiply(denominator.modInverse(N)).mod(N);
            result = result.add(share.share.multiply(lagrangeCoeff)).mod(N);
        }

        return result;
    }

    /**
     * 同态加法：两个分片相加
     */
    public static Report addShares(Report share1, Report share2) {
        if (share1.index != share2.index) {
            throw new IllegalArgumentException("只能对相同索引的分片进行加法运算");
        }

        BigInteger newValue = share1.share.add(share2.share).mod(N);
        BigInteger newR = share1.r.add(share2.r).mod(N);
        ECPoint newCommitment = pointAdd(share1.commitment, share2.commitment);

        return new Report(share1.index, newValue, newR, newCommitment);
    }

    /**
     * 同态标量乘法：分片乘以标量
     */
    public static Report scalarMultiplyShare(Report share, BigInteger scalar) {
        BigInteger newValue = share.share.multiply(scalar).mod(N);
        BigInteger newR = share.r.multiply(scalar).mod(N);
        ECPoint newCommitment = scalarMultiply(scalar, share.commitment);

        return new Report(share.index, newValue, newR, newCommitment);
    }

    /**
     *
     * @param a
     * @param m
     * @return
     * 计算模逆元
     */
    public static BigInteger modInverse(BigInteger a, BigInteger m) {
        if (a.gcd(m).equals(BigInteger.ONE)) {
            return a.modInverse(m);
        } else {
            throw new ArithmeticException("模逆元不存在");
        }
    }

    /**
     * 演示程序
     */
    public static void main(String[] args) {
        System.out.println("=== Pedersen秘密共享演示 ===");

        try {
            // 1. 生成秘密和承诺
            BigInteger secret = new BigInteger("23151214160");
            System.out.println("原始秘密: " + secret);

//            PedersenCommitment commitment = commit(secret);
//            System.out.println("Pedersen承诺: " + commitment.commitment);
//            System.out.println("承诺验证: " + verifyCommitment(commitment));

            // 2. 生成秘密分片
            int threshold = 2;
            int numShares = 3;
            List<Report> shares = generateShares(secret, threshold, numShares);

            System.out.println("\n=== 生成的分片 ===");
            for (Report share : shares) {
                System.out.println(share);
            }

            // 3. 重构秘密
            System.out.println("\n=== 秘密重构 ===");
            BigInteger reconstructed = reconstructSecret(shares, threshold);
            System.out.println("重构的秘密: " + reconstructed);
            System.out.println("重构验证: " + secret.equals(reconstructed));

            // 4. 同态运算演示
            System.out.println("\n=== 同态运算演示 ===");

            // 生成另一个秘密的分片
            BigInteger secret2 = new BigInteger("98765432109876543210");
            List<Report> shares2 = generateShares(secret2, threshold, numShares);

            // 同态加法
            List<Report> sumShares = new ArrayList<>();
            for (int i = 0; i < numShares; i++) {
                sumShares.add(addShares(shares.get(i), shares2.get(i)));
            }

            BigInteger sumReconstructed = reconstructSecret(sumShares, threshold);
            BigInteger expectedSum = secret.add(secret2).mod(N);

            System.out.println("秘密1: " + secret);
            System.out.println("秘密2: " + secret2);
            System.out.println("期望和: " + expectedSum);
            System.out.println("同态加法重构: " + sumReconstructed);
            System.out.println("同态加法验证: " + expectedSum.equals(sumReconstructed));

            // 同态标量乘法
            BigInteger scalar = BigInteger.valueOf(3);
            List<Report> scaledShares = new ArrayList<>();
            for (Report share : shares) {
                scaledShares.add(scalarMultiplyShare(share, scalar));
            }

            BigInteger scaledReconstructed = reconstructSecret(scaledShares, threshold);
            BigInteger expectedScaled = secret.multiply(scalar).mod(N);

            System.out.println("\n标量: " + scalar);
            System.out.println("期望结果: " + expectedScaled);
            System.out.println("同态标量乘法重构: " + scaledReconstructed);
            System.out.println("同态标量乘法验证: " + expectedScaled.equals(scaledReconstructed));

        } catch (Exception e) {
            System.err.println("演示程序出错: " + e.getMessage());
            e.printStackTrace();
        }
    }

}