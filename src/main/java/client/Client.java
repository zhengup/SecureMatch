package client;

import common.EncryptionResult;
import common.Report;
import utils.*;

import java.io.*;
import java.math.BigInteger;
import java.util.Base64;
import java.util.List;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.crypto.SecretKey;

public class Client {
    private static final String Source_DIR = "ClientFiles/";
    private static final String Report_DIR = "ServerFiles/Reports/";

    public static void main(String[] args) {
//        if (args.length != 1) {
//            System.out.println("使用方法: java User <序号>");
//            System.out.println("示例: java User 1");
//            return;
//        }
//
//        String clientID = args[0];
        String clientID = "1";

        try {
            System.out.println("=== 用户端启动 ===");
            System.out.println("ID: " + clientID);

            // 创建Reports目录
//            File ReportDir = new File(Report_DIR);
//            if (!ReportDir.exists()) {
//                ReportDir.mkdirs();
//            }
            /**
             * TODO：从clientfiles读取指控内容，将ID和type字段组合，然后hash在共享（vss）给server，用于生成标签
             * TODO：使用AES加密report，密文直接发送给server1，key共享给服务器
             */

            ObjectMapper mapper = new ObjectMapper();
            //String path = Source_DIR + "report" +(clientID)+ ".json";
            //System.out.println(path);
            JsonNode root = mapper.readTree(new File(Source_DIR + "report" +(clientID)+ ".json"));

            // 将ID和type字段组合，hash
            String id = root.get("ID").asText();
            String type = root.get("type").asText();
            String joinedIT = id + type;
            System.out.println(joinedIT);
            BigInteger hashedIT = HashUtil.hashString(joinedIT).mod(PedersenUtil.P);
            // 将hash转换为数值
            System.out.println("转换后的数值: " + hashedIT.toString());

            // 生成秘密分片
            //List<Report> Reports = ShamirUtils.generateShamirShares(secret, ShamirUtils.THRESHOLD, 3);
            List<Report> Reports = PedersenUtil.generateShares(hashedIT, PedersenUtil.THRESHOLD, 3);

            // 生成AES密钥
            SecretKey key = AESUtil.generateKey();
            String keyFile = Source_DIR + "client" + clientID + "_AESKey" + ".txt";
            AESUtil.saveKeyToFile(key, keyFile);
            // 加密Details
            String details = root.get("details").asText();
            String encryptedDetails = AESUtil.encryptToString(details, key);
            // share Details密文

            // 所有需要share的输入，包括id的hash，对称加密密钥key，加密密文(只填充不share)
            BigInteger[] allSecret = {hashedIT, new BigInteger(1, key.getEncoded())};
            List<Report> reports = PedersenUtil.generateShares(allSecret,encryptedDetails,PedersenUtil.THRESHOLD, 3);


            // 保存分片到文件
            for (int i = 0; i < Reports.size(); i++) {
                String filename = Report_DIR + "server" + (i + 1) + ".txt";
                saveReportToFile(Reports.get(i), filename);
                System.out.println("分片 " + (i + 1) + " 已保存到: " + filename);
                System.out.println("  内容: " + Reports.get(i));
            }

            System.out.println("\n=== 秘密分片完成 ===");
            System.out.println("请运行MPC服务器进行联合计算:");
            System.out.println("java MPCServer 1");
            System.out.println("java MPCServer 2");
            System.out.println("java MPCServer 3");

        } catch (Exception e) {
            System.err.println("用户端运行出错: " + e.getMessage());
            e.printStackTrace();
        }
    }


    /**
     * 将分片保存到文件
     */
    private static void saveReportToFile(Report Report, String filename) throws IOException {
        try (PrintWriter writer = new PrintWriter(new FileWriter(filename))) {
            writer.println(Report.toString());
        }
    }
}
