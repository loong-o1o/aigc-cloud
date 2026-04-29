package com.aigc.model;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * AIGC 平台模型管理服务启动类
 *
 * <p>核心职责：
 * <ul>
 *   <li>跨平台模型统一调用接口（屏蔽厂商差异）</li>
 *   <li>参数映射与转换（统一参数 ↔ 厂商参数）</li>
 *   <li>模型路由（权重轮询、健康优先）</li>
 *   <li>熔断降级（Redis 状态 + 备用模型切换）</li>
 *   <li>自动重试（Reactor retryWhen + 指数退避）</li>
 *   <li>调用日志记录（MongoDB）</li>
 * </ul>
 */
@SpringBootApplication
@EnableDiscoveryClient
public class AigcModelApplication {

    public static void main(String[] args) {
        SpringApplication.run(AigcModelApplication.class, args);
    }
}
