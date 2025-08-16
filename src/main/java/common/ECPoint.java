package common;

import java.math.BigInteger;

/**
 * 椭圆曲线点类
 */
public class ECPoint {
    public final BigInteger x;
    public final BigInteger y;
    public final boolean isIdentity; // 无穷远点标记
    // 无穷远点构造器
    public ECPoint() {
        this.x = null;
        this.y = null;
        this.isIdentity = true;
    }
    // 普通点构造器
    public ECPoint(BigInteger x, BigInteger y) {
        this.x = x;
        this.y = y;
        this.isIdentity = false;
    }
    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof ECPoint)) return false;
        ECPoint other = (ECPoint) obj;
        if (this.isIdentity && other.isIdentity) return true;
        if (this.isIdentity || other.isIdentity) return false;
        return this.x.equals(other.x) && this.y.equals(other.y);
    }
    @Override
    public String toString() {
        if (isIdentity) return "O (Identity)";
        return "(" + x + "," + y + ")";
    }

    public static ECPoint fromString(String str) {
        if ("O".equals(str.trim())) {
            return new ECPoint();
        }
        String[] parts = str.trim().replace("(", "").replace(")", "").split(",");
        return new ECPoint(new BigInteger(parts[0]), new BigInteger(parts[1]));
    }
}
