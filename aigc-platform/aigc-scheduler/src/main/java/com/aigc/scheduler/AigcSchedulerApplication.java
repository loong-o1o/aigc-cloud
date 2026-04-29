package com.aigc.scheduler;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * AIGC定时任务服务启动类
 * <p>
 * 基于XXL-JOB实现分布式定时任务调度，负责：
 * <ul>
 *     <li>计费结算（日结/月结/配额重置）</li>
 *     <li>任务维护（超时扫描/僵尸清理/历史归档）</li>
 *     <li>模型健康检查（全量检查/熔断探测）</li>
 *     <li>统计报表生成（日报/周报）</li>
 * </ul>
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@SpringBootApplication(scanBasePackages = {"com.aigc.scheduler", "com.aigc.base"})
@EnableDiscoveryClient
@EnableFeignClients(basePackages = "com.aigc.scheduler.client")
@EnableScheduling
public class AigcSchedulerApplication {

    public static void main(String[] args) {
        SpringApplication.run(AigcSchedulerApplication.class, args);
    }
}
