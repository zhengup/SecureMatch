package utils;

import common.Report;

import java.math.BigInteger;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

public class ShamirUtil {
    public static final BigInteger PRIME = new BigInteger("F0FB40DEB55DDBB6F108C251A913B9F31F082A761BC4CEA052257CE166FC6AC5502DBBE8384801E220115B77E2E166356A6CDAA49AA840B5D0FFF09F00144BEB", 16); // 2^31 - 1
    public static final int THRESHOLD = 2;
    private static final SecureRandom random = new SecureRandom();

    /**
     * 生成Shamir秘密共享
     */
    public static List<Report> generateShamirShares(BigInteger secret, int threshold, int numShamirShares) {
        // 生成随机多项式系数
        List<BigInteger> coefficients = new ArrayList<>();
        coefficients.add(secret); // 常数项是秘密

        for (int i = 1; i < threshold; i++) {
            coefficients.add(new BigInteger(PRIME.bitLength(), random).mod(PRIME));
        }

        // 计算分片
        List<Report> ShamirShares = new ArrayList<>();
        for (int x = 1; x <= numShamirShares; x++) {
            BigInteger y = evaluatePolynomial(coefficients, BigInteger.valueOf(x));
            ShamirShares.add(new Report(x, y));
        }

        return ShamirShares;
    }

    /**
     * 计算多项式在点x处的值
     */
    private static BigInteger evaluatePolynomial(List<BigInteger> coefficients, BigInteger x) {
        BigInteger result = BigInteger.ZERO;
        BigInteger xPower = BigInteger.ONE;

        for (BigInteger coeff : coefficients) {
            result = result.add(coeff.multiply(xPower)).mod(PRIME);
            xPower = xPower.multiply(x).mod(PRIME);
        }

        return result;
    }

    /**
     * 使用拉格朗日插值重构秘密
     */
    public static BigInteger reconstructSecret(List<Report> ShamirShares) {
        if (ShamirShares.size() < THRESHOLD) {
            throw new IllegalArgumentException("分片数量不足，无法重构秘密");
        }

        BigInteger result = BigInteger.ZERO;

        for (int i = 0; i < ShamirShares.size(); i++) {
            Report ShamirShare = ShamirShares.get(i);
            BigInteger numerator = BigInteger.ONE;
            BigInteger denominator = BigInteger.ONE;

            for (int j = 0; j < ShamirShares.size(); j++) {
                if (i != j) {
                    Report otherShamirShare = ShamirShares.get(j);
                    numerator = numerator.multiply(BigInteger.valueOf(-otherShamirShare.index)).mod(PRIME);
                    denominator = denominator.multiply(
                            BigInteger.valueOf(ShamirShare.index - otherShamirShare.index)).mod(PRIME);
                }
            }

            // 计算模逆
            BigInteger lagrangeCoeff = numerator.multiply(modInverse(denominator, PRIME)).mod(PRIME);
            result = result.add(ShamirShare.share.multiply(lagrangeCoeff)).mod(PRIME);
        }

        return result.mod(PRIME);
    }

    /**
     * 计算模逆元
     */
    public static BigInteger modInverse(BigInteger a, BigInteger m) {
        if (a.gcd(m).equals(BigInteger.ONE)) {
            return a.modInverse(m);
        } else {
            throw new ArithmeticException("模逆元不存在");
        }
    }
}
