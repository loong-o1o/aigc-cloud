package com.aigc.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * AIGC 平台 API 网关启动类
 *
 * <p>基于 Spring Cloud Gateway（Netty），提供：
 * <ul>
 *   <li>统一路由转发</li>
 *   <li>JWT 认证</li>
 *   <li>全局限流</li>
 *   <li>跨域处理</li>
 *   <li>IP 黑名单拦截</li>
 *   <li>TraceId 注入</li>
 * </ul>
 *
 * <p>Profile 说明：
 * <ul>
 *   <li>local: 本地开发，禁用 Nacos，直连本地服务</li>
 *   <li>dev: 开发环境，启用 Nacos</li>
 *   <li>prod: 生产环境，启用 Nacos</li>
 * </ul>
 */
@SpringBootApplication
public class AigcGatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(AigcGatewayApplication.class, args);
    }
}
