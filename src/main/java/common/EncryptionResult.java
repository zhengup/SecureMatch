package common;

public class EncryptionResult {
    public final byte[] cipherText;
    public final byte[] iv;

    public EncryptionResult(byte[] cipherText, byte[] iv) {
        this.cipherText = cipherText;
        this.iv = iv;
    }
}