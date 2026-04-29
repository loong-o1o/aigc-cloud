package com.aigc.task;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * AIGC 平台任务调度服务启动类
 *
 * <p>核心职责：
 * <ul>
 *   <li>异步任务生命周期管理（创建/查询/取消）</li>
 *   <li>任务状态机（PENDING→PROCESSING→SUCCESS/FAILED/TIMEOUT）</li>
 *   <li>SSE 实时状态推送（Sinks.Many 多播）</li>
 *   <li>RabbitMQ 任务消费（图像/视频/音频 Worker）</li>
 *   <li>双语错误记录（原始错误 + 中文友好提示）</li>
 * </ul>
 */
@SpringBootApplication
@EnableDiscoveryClient
public class AigcTaskApplication {

    public static void main(String[] args) {
        SpringApplication.run(AigcTaskApplication.class, args);
    }
}
