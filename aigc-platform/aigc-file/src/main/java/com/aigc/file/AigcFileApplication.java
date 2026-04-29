package com.aigc.file;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * AIGC 平台文件存储服务启动类
 *
 * <p>核心职责：
 * <ul>
 *   <li>文件上传至火山云 TOS</li>
 *   <li>生成预签名 URL（含有效期）</li>
 *   <li>文件元数据管理</li>
 *   <li>文件删除（同步清理 TOS 对象）</li>
 * </ul>
 */
@SpringBootApplication
@EnableDiscoveryClient
public class AigcFileApplication {

    public static void main(String[] args) {
        SpringApplication.run(AigcFileApplication.class, args);
    }
}
