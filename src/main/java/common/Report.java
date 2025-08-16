package common;

import java.math.BigInteger;

public class Report {
    // 序号
    public int index;
    // id share si
    public BigInteger share;
    // ri
    public BigInteger r = null;
    // 承诺
    public ECPoint commitment = null;
    // 对称密钥share
    public BigInteger keyShare;
    // 密钥ri
    public BigInteger rKey = null;
    // 密钥承诺
    public BigInteger commitmentKey = null;
    // 加密密文
    public String encryptedReport;


    public Report(int index, BigInteger share) {
        this.index = index;
        this.share = share;
    }
    public Report(int index, BigInteger share, BigInteger r, ECPoint commmitment) {
        this.index = index;
        this.share = share;
        this.r = r;
        this.commitment = commmitment;
    }

    public Report(int index, BigInteger share, BigInteger r, ECPoint commitment, BigInteger keyShare, BigInteger rKey, BigInteger commitmentKey, String encryptedReport) {
        this.index = index;
        this.share = share;
        this.r = r;
        this.commitment = commitment;
        this.keyShare = keyShare;
        this.rKey = rKey;
        this.commitmentKey = commitmentKey;
        this.encryptedReport = encryptedReport;
    }

    @Override
    public String toString() {
        return String.format("%d;%s;%s;%s", index, share, r, commitment);
    }

    public static Report fromString(String str) {
        String[] parts = str.trim().split(";");
        //System.out.println(parts[3]);
        return new Report(Integer.parseInt(parts[0]), new BigInteger(parts[1]), new BigInteger(parts[2]), ECPoint.fromString(parts[3]));
    }
}
