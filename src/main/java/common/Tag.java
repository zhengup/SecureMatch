package common;

import java.math.BigInteger;

public class Tag {

    // share si
    public final BigInteger share;
    // ri
    public BigInteger r = null;
    // 承诺
    public ECPoint commitment = null;

    public Tag(BigInteger share, BigInteger r, ECPoint commitment) {
        this.share = share;
        this.r = r;
        this.commitment = commitment;
    }
}
