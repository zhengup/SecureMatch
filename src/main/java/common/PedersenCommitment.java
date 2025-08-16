//package utils;
//
//import java.math.BigInteger; /**
// * Pedersen承诺类
// */
//public class PedersenCommitment {
//    public final ECPoint commitment;     // 承诺值 C = aG + bH
//    public final BigInteger secret;      // 秘密值 a
//    public final BigInteger blinding;    // 盲化因子 b
//
//    public PedersenCommitment(ECPoint commitment, BigInteger secret, BigInteger blinding) {
//        this.commitment = commitment;
//        this.secret = secret;
//        this.blinding = blinding;
//    }
//
//    @Override
//    public String toString() {
//        return "(" + commitment + ", " + secret + ", " + blinding + ")";
//    }
//}
