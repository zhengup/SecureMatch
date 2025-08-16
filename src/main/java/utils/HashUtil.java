package utils;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class HashUtil {

    public static BigInteger hashString(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hashedBytes = md.digest(input.getBytes());
            // 转成16进制字符串
//            StringBuilder sb = new StringBuilder();
//            for (byte b : hashedBytes) {
//                sb.append(String.format("%02x", b)); // 2位16进制，不足补0
//            }
//            return sb.toString();
            return new BigInteger(1,hashedBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("算法不支持: " + e);
        }
    }
}
