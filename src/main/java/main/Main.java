package main;

import client.Client;
import server.MPCServer;

public class Main {
    //    public static void main(String[] args) {
//        System.out.println("=== 安全匹配系统演示 ===");
//
//        try {
//            // 1. 模拟用户操作
//            System.out.println("步骤1: 用户生成秘密分片");
//            Client.main(new String[]{"23151214160"});
//
//            Thread.sleep(1000);
//
//            // 2. 模拟服务器操作
//            System.out.println("\n步骤2: 启动MPC服务器");
//
//            // 创建三个服务器线程
//            Thread server1 = new Thread(() -> MPCServer.main(new String[]{"1"}));
//            Thread server2 = new Thread(() -> MPCServer.main(new String[]{"2"}));
//            Thread server3 = new Thread(() -> MPCServer.main(new String[]{"3"}));
//
//            server1.start();
//            server2.start();
//            server3.start();
//
//            // 等待所有服务器完成
//            server1.join();
//            server2.join();
//            server3.join();
//
//            System.out.println("\n=== 系统演示完成 ===");
//
//        } catch (Exception e) {
//            System.err.println("系统演示出错: " + e.getMessage());
//            e.printStackTrace();
//        }
//    }
    public static void main(String[] args) {
        System.out.println("=== 安全匹配系统演示 ===");

        try {
            // 1. 模拟用户操作
            System.out.println("步骤1: 用户生成秘密分片");
            Client.main(new String[]{"2"});

            Thread.sleep(1000);

            // 2. 模拟服务器操作
            System.out.println("\n步骤2: 启动MPC服务器");

            // 创建三个服务器线程
            Thread server1 = new Thread(() -> MPCServer.main(new String[]{"1"}));
            Thread server2 = new Thread(() -> MPCServer.main(new String[]{"2"}));
            Thread server3 = new Thread(() -> MPCServer.main(new String[]{"3"}));

            server1.start();
            server2.start();
            server3.start();

            // 等待所有服务器完成
            server1.join();
            server2.join();
            server3.join();

            System.out.println("\n=== 系统演示完成 ===");

        } catch (Exception e) {
            System.err.println("系统演示出错: " + e.getMessage());
            e.printStackTrace();
        }
    }
}
