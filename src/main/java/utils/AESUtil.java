package utils;

import javax.crypto.*;
import javax.crypto.spec.*;
import java.io.*;
import java.math.BigInteger;
import java.nio.file.*;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

import common.EncryptionResult;

/**
 * AES加密工具类 - 支持文件加解密
 */
public class AESUtil {

    // AES加密算法配置
    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES/CBC/PKCS5Padding";
    private static final String KEY_ALGORITHM = "AES";
    private static final int KEY_LENGTH = 256; // 256位密钥
    private static final int IV_LENGTH = 16;   // 16字节初始化向量

    private static final SecureRandom secureRandom = new SecureRandom();

    /**
     * 生成AES密钥
     */
    public static SecretKey generateKey() throws NoSuchAlgorithmException {
        KeyGenerator keyGenerator = KeyGenerator.getInstance(KEY_ALGORITHM);
        keyGenerator.init(KEY_LENGTH);
        return keyGenerator.generateKey();
    }

    /**
     * 从字符串生成AES密钥（使用密码派生）
     */
    public static SecretKey generateKeyFromPassword(String password) {
        try {
            // 使用SHA-256对密码进行哈希，取前32字节作为密钥
            java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
            byte[] keyBytes = digest.digest(password.getBytes("UTF-8"));
            return new SecretKeySpec(keyBytes, KEY_ALGORITHM);
        } catch (Exception e) {
            throw new RuntimeException("密钥生成失败", e);
        }
    }

    /**
     * 生成随机初始化向量
     */
    public static byte[] generateIV() {
        byte[] iv = new byte[IV_LENGTH];
        secureRandom.nextBytes(iv);
        return iv;
    }

    /**
     * 加密字符串
     */
    public static EncryptionResult encrypt(String plainText, SecretKey key) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);

        // 生成随机IV
        byte[] iv = generateIV();
        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        // 初始化加密器
        cipher.init(Cipher.ENCRYPT_MODE, key, ivSpec);

        // 执行加密
        byte[] cipherText = cipher.doFinal(plainText.getBytes("UTF-8"));

        return new EncryptionResult(cipherText, iv);
    }

    /**
     * 解密字符串
     */
    public static String decrypt(byte[] cipherText, SecretKey key, byte[] iv) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        IvParameterSpec ivSpec = new IvParameterSpec(iv);

        // 初始化解密器
        cipher.init(Cipher.DECRYPT_MODE, key, ivSpec);

        // 执行解密
        byte[] plainText = cipher.doFinal(cipherText);

        return new String(plainText, "UTF-8");
    }

    /**
     * 加密文件内容
     */
    public static void encryptFile(String inputFilePath, String outputFilePath, SecretKey key) throws Exception {
        System.out.println("开始加密文件: " + inputFilePath);

        // 读取原文件内容
        String content = readFileAsString(inputFilePath);
        System.out.println("原文件内容长度: " + content.length() + " 字符");

        // 加密内容
        EncryptionResult result = encrypt(content, key);

        // 构建加密文件格式：IV + 密文
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        outputStream.write(result.iv);
        outputStream.write(result.cipherText);

        // 写入加密文件
        Files.write(Paths.get(outputFilePath), outputStream.toByteArray());

        System.out.println("文件加密完成，保存到: " + outputFilePath);
        System.out.println("加密后文件大小: " + Files.size(Paths.get(outputFilePath)) + " 字节");
    }

    /**
     * 解密文件内容
     */
    public static void decryptFile(String inputFilePath, String outputFilePath, SecretKey key) throws Exception {
        System.out.println("开始解密文件: " + inputFilePath);

        // 读取加密文件
        byte[] encryptedData = Files.readAllBytes(Paths.get(inputFilePath));
        System.out.println("加密文件大小: " + encryptedData.length + " 字节");

        // 提取IV和密文
        byte[] iv = new byte[IV_LENGTH];
        byte[] cipherText = new byte[encryptedData.length - IV_LENGTH];

        System.arraycopy(encryptedData, 0, iv, 0, IV_LENGTH);
        System.arraycopy(encryptedData, IV_LENGTH, cipherText, 0, cipherText.length);

        // 解密内容
        String decryptedContent = decrypt(cipherText, key, iv);

        // 写入解密文件
        Files.write(Paths.get(outputFilePath), decryptedContent.getBytes("UTF-8"));

        System.out.println("文件解密完成，保存到: " + outputFilePath);
        System.out.println("解密后内容长度: " + decryptedContent.length() + " 字符");
    }

    /**
     * 加密文件并保存为Base64格式
     */
    public static void encryptFileToBase64(String inputFilePath, String outputFilePath, SecretKey key) throws Exception {
        System.out.println("开始加密文件到Base64格式: " + inputFilePath);

        // 读取原文件内容
        String content = readFileAsString(inputFilePath);

        // 加密内容
        EncryptionResult result = encrypt(content, key);

        // 构建加密数据：IV + 密文
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        outputStream.write(result.iv);
        outputStream.write(result.cipherText);

        // 转换为Base64并保存
        String base64Encrypted = Base64.getEncoder().encodeToString(outputStream.toByteArray());
        Files.write(Paths.get(outputFilePath), base64Encrypted.getBytes("UTF-8"));

        System.out.println("文件加密为Base64完成，保存到: " + outputFilePath);
    }

    /**
     * 从Base64格式解密文件
     */
    public static void decryptFileFromBase64(String inputFilePath, String outputFilePath, SecretKey key) throws Exception {
        System.out.println("开始从Base64格式解密文件: " + inputFilePath);

        // 读取Base64加密数据
        String base64Data = readFileAsString(inputFilePath);
        byte[] encryptedData = Base64.getDecoder().decode(base64Data);

        // 提取IV和密文
        byte[] iv = new byte[IV_LENGTH];
        byte[] cipherText = new byte[encryptedData.length - IV_LENGTH];

        System.arraycopy(encryptedData, 0, iv, 0, IV_LENGTH);
        System.arraycopy(encryptedData, IV_LENGTH, cipherText, 0, cipherText.length);

        // 解密内容
        String decryptedContent = decrypt(cipherText, key, iv);

        // 写入解密文件
        Files.write(Paths.get(outputFilePath), decryptedContent.getBytes("UTF-8"));

        System.out.println("从Base64解密完成，保存到: " + outputFilePath);
    }

    /**
     * 加密文件并返回Base64 String
     */
    public static String encryptToString(String str, SecretKey key) throws Exception {
        EncryptionResult result = AESUtil.encrypt(str, key);
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        outputStream.write(result.iv);
        outputStream.write(result.cipherText);
        return Base64.getEncoder().encodeToString(outputStream.toByteArray());
    }

    /**
     * 从Base64格式解密文件
     */

    /**
     * 保存密钥到文件
     */
    public static void saveKeyToFile(SecretKey key, String keyFilePath) throws IOException {
        String base64Key = Base64.getEncoder().encodeToString(key.getEncoded());
        Files.write(Paths.get(keyFilePath), base64Key.getBytes("UTF-8"));
        System.out.println("密钥已保存到: " + keyFilePath);
    }

    /**
     * 从文件加载密钥
     */
    public static SecretKey loadKeyFromFile(String keyFilePath) throws IOException {
        String base64Key = readFileAsString(keyFilePath);
        byte[] keyBytes = Base64.getDecoder().decode(base64Key);
        return new SecretKeySpec(keyBytes, KEY_ALGORITHM);
    }

    /**
     * 读取文件内容为字符串
     */
    private static String readFileAsString(String filePath) throws IOException {
        return new String(Files.readAllBytes(Paths.get(filePath)), "UTF-8");
    }

    /**
     * 创建测试文件
     */
    public static void createTestFile(String filePath, String content) throws IOException {
        Files.write(Paths.get(filePath), content.getBytes("UTF-8"));
        System.out.println("测试文件已创建: " + filePath);
    }

    /**
     * 加密结果类
     */
//    public static class EncryptionResult {
//        public final byte[] cipherText;
//        public final byte[] iv;
//
//        public EncryptionResult(byte[] cipherText, byte[] iv) {
//            this.cipherText = cipherText;
//            this.iv = iv;
//        }
//    }

    /**
     * 演示程序
     */
    public static void main(String[] args) {
        System.out.println("=== AES文件加解密演示 ===");

        try {
            // 文件路径配置
            String originalFile = "test_input.txt";
            String encryptedFile = "test_encrypted.dat";
            String decryptedFile = "test_decrypted.txt";
            String base64EncryptedFile = "test_encrypted_base64.txt";
            String keyFile = "aes_key.txt";

            // 1. 创建测试文件
            System.out.println("\n=== 步骤1: 创建测试文件 ===");
            String testContent = "这是一个AES加密测试文件。\n" +
                    "包含中文和English混合内容。\n" +
                    "测试时间: " + new java.util.Date() + "\n" +
                    "这个文件将被AES-256加密保护。\n" +
                    "密钥长度: 256位\n" +
                    "加密模式: CBC\n" +
                    "填充方式: PKCS5Padding";

            createTestFile(originalFile, testContent);

            // 2. 生成密钥
            System.out.println("\n=== 步骤2: 生成AES密钥 ===");
            SecretKey key = generateKey();
            System.out.println("AES密钥生成完成");

            // 也可以从密码生成密钥
            SecretKey passwordKey = generateKeyFromPassword("MySecretPassword123!");
            System.out.println("从密码生成的密钥创建完成");

            // 保存密钥到文件
            saveKeyToFile(key, keyFile);

            // 3. 二进制格式加密
            System.out.println("\n=== 步骤3: 二进制格式加密 ===");
            encryptFile(originalFile, encryptedFile, key);

            // 4. Base64格式加密
            System.out.println("\n=== 步骤4: Base64格式加密 ===");
            encryptFileToBase64(originalFile, base64EncryptedFile, key);

            // 5. 解密测试
            System.out.println("\n=== 步骤5: 解密测试 ===");

            // 从文件加载密钥
            SecretKey loadedKey = loadKeyFromFile(keyFile);
            System.out.println("密钥从文件加载成功");

            // 解密二进制格式
            decryptFile(encryptedFile, decryptedFile, loadedKey);

            // 解密Base64格式
            decryptFileFromBase64(base64EncryptedFile, "test_decrypted_from_base64.txt", loadedKey);

            // 6. 验证结果
            System.out.println("\n=== 步骤6: 验证结果 ===");
            String originalContent = readFileAsString(originalFile);
            String decryptedContent = readFileAsString(decryptedFile);
            String decryptedFromBase64 = readFileAsString("test_decrypted_from_base64.txt");

            System.out.println("原文件与二进制解密结果一致: " + originalContent.equals(decryptedContent));
            System.out.println("原文件与Base64解密结果一致: " + originalContent.equals(decryptedFromBase64));

            // 7. 文件大小比较
            System.out.println("\n=== 步骤7: 文件大小比较 ===");
            System.out.println("原文件大小: " + Files.size(Paths.get(originalFile)) + " 字节");
            System.out.println("二进制加密文件大小: " + Files.size(Paths.get(encryptedFile)) + " 字节");
            System.out.println("Base64加密文件大小: " + Files.size(Paths.get(base64EncryptedFile)) + " 字节");

            // 8. 密码基础的加解密演示
            System.out.println("\n=== 步骤8: 基于密码的加解密 ===");
            String password = "MyStrongPassword123!@#";
            SecretKey pwdKey = generateKeyFromPassword(password);

            encryptFile(originalFile, "password_encrypted.dat", pwdKey);
            decryptFile("password_encrypted.dat", "password_decrypted.txt", pwdKey);

            String pwdDecrypted = readFileAsString("password_decrypted.txt");
            System.out.println("密码加解密验证: " + originalContent.equals(pwdDecrypted));

            System.out.println("\n=== AES文件加解密演示完成 ===");

        } catch (Exception e) {
            System.err.println("演示程序出错: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
