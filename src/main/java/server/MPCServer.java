package server;

import com.fasterxml.jackson.core.type.TypeReference;
import common.Report;
import utils.*;

import java.io.File;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.ObjectMapper;

public class MPCServer {
    private static final String Report_DIR = "ServerFiles/Reports/";
    private static final String Tags_DIR = "ServerFiles/Tags/";

    public static void main(String[] args) {
        if (args.length != 1) {
            System.out.println("使用方法: java MPCServer <服务器ID>");
            System.out.println("服务器ID: 1, 2, 或 3");
            return;
        }

        int serverId = Integer.parseInt(args[0]);

        /**
         * TODO：server读取自己的share，首先验证是否正确（vss），然后联合生成用于匹配的标签
         * TODO：进行匹配，完成后揭露对称加密的密钥。
         */

        try {
            System.out.println("=== MPC服务器 " + serverId + " 启动 ===");

            // 读取自己的分片
            String filename = Report_DIR + "server" + serverId + ".txt";
            Report myReport = loadReportFromFile(filename);
            System.out.println("从文件读取分片: " + myReport);

            // 等待其他服务器准备就绪
            waitForOtherServers();

            // 读取所有分片进行联合计算
            List<Report> allReports = loadAllReports();
            System.out.println("读取到 " + allReports.size() + " 个分片");

            // 执行MPC计算
            performMPCComputation(allReports, serverId);

        } catch (Exception e) {
            System.err.println("服务器 " + serverId + " 运行出错: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 从文件加载分片
     */
    private static Report loadReportFromFile(String filename) throws IOException {
        String content = new String(Files.readAllBytes(Paths.get(filename))).trim();
        return Report.fromString(content);
    }

    /**
     * 加载所有分片
     */
    private static List<Report> loadAllReports() throws IOException {
        List<Report> Reports = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            String filename = Report_DIR + "server" + i + ".txt";
            File file = new File(filename);
            if (file.exists()) {
                Reports.add(loadReportFromFile(filename));
            }
        }
        return Reports;
    }

    /**
     * 等待其他服务器准备就绪（简化实现）
     */
    private static void waitForOtherServers() {
        System.out.println("等待其他服务器准备就绪...");
        try {
            Thread.sleep(2000); // 简单等待2秒
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * 承诺验证
     */
    private static boolean verifyShares(Report report) {
        return PedersenUtil.verifyCommitment(report.share, report.commitment, report.r);
    }

    /**
     * 执行MPC计算
     * TODO：服务器要来判断匹配是否达到了阈值
     */
    private static void performMPCComputation(List<Report> Reports, int serverId) throws IOException {
        if (Reports.size() < ShamirUtil.THRESHOLD) {
            System.out.println("分片数量不足，需要至少 " + ShamirUtil.THRESHOLD + " 个分片");
            return;
        }

        boolean allOk = true;
        for(Report report : Reports) {
            boolean isValid = verifyShares(report);
            System.out.println("服务器 " + report.index + " 分片验证: " + (isValid ? "通过" : "失败"));
            if (!isValid) {
                allOk = false;
            }
        }
        if (!allOk) {
            System.err.println("❌ 分片验证失败，存在无效分片！");
            return;
        }

        // 只有服务器1执行计算（避免重复计算）
        if (serverId == 1) {
            System.out.println("\n=== 开始MPC联合计算 ===");

            // 使用前两个分片进行计算
            List<Report> computeReports = Reports.subList(0, PedersenUtil.THRESHOLD);

            // 重构原始秘密
            BigInteger secret = PedersenUtil.reconstructSecret(computeReports, PedersenUtil.THRESHOLD);
            System.out.println("重构的原始秘密: " + secret);

            // 计算倒数
            BigInteger inverse = PedersenUtil.modInverse(secret, ShamirUtil.PRIME);
            System.out.println("计算得到的倒数: " + inverse);

            // 验证结果
            BigInteger verification = secret.multiply(inverse).mod(ShamirUtil.PRIME);
            System.out.println("验证 (秘密 × 倒数) mod "  + " = " + verification);

            // 保存结果到文件
            saveResultToFile(inverse.toString());
            System.out.println("计算结果已保存到: " + Tags_DIR + "Tags.json");

            System.out.println("\n=== MPC计算完成 ===");
        } else {
            System.out.println("等待服务器1完成计算...");
            // 等待结果文件生成
            //aitForResult();
            //BigInteger result = loadResultFromFile();
            //System.out.println(serverId + "从结果文件读取到倒数: " + result);
            System.out.println("Tags.json:" + Files.readString(Paths.get("ServerFiles/Tags/Tags.json")));
        }
    }

    /**
     * 保存结果到文件
     */
    private static void saveResultToFile(String tag) throws IOException {
        ObjectMapper mapper = new ObjectMapper();
        File file = new File(Tags_DIR + "Tags.json");
        Map<String, Integer> tagsMap = new HashMap<>();

        try {
            // 如果文件存在且不为空，则读取已有内容
            if (file.exists() && file.length() > 0) {
                tagsMap = mapper.readValue(file, new TypeReference<>() {});
            }

            // 更新或新增键
            tagsMap.put(tag, tagsMap.getOrDefault(tag, 0) + 1);

            // 写回文件
            mapper.writerWithDefaultPrettyPrinter().writeValue(file, tagsMap);
            System.out.println("写入成功：" + tag + " -> " + tagsMap.get(tag));

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

}

    /**
     * 等待结果文件生成
     * TODO: 需要加一个同步等待，只有当1计算完成后，其他服务器才读取
     */
//    private static void waitForResult() {
//        File resultFile = new File();
//        while (!resultFile.exists()) {
//            try {
//                Thread.sleep(3000);
//            } catch (InterruptedException e) {
//                Thread.currentThread().interrupt();
//                break;
//            }
//        }
//    }

    /**
     * 从文件加载计算结果
     */
//    private static BigInteger loadResultFromFile() throws IOException {
//
//        String content = new String(Files.readAllBytes(Paths.get(RESULT_FILE))).trim();
//        return new BigInteger(content);
//    }
//}
