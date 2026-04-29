package com.aigc.admin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * AIGC 平台管理后台服务启动类
 *
 * <p>核心职责：
 * <ul>
 *   <li>模型配置管理（CRUD + 热发布 + 熔断控制）</li>
 *   <li>用户/租户管理（封禁/解封/配额调整）</li>
 *   <li>任务监控与干预（查询/重试/原始错误查看）</li>
 *   <li>账单财务管理（查询/导出/规则配置）</li>
 *   <li>管理员独立认证（与 C 端 JWT 隔离）</li>
 * </ul>
 */
@SpringBootApplication
@EnableDiscoveryClient
public class AigcAdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(AigcAdminApplication.class, args);
    }
}
