package com.aigc.billing;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * AIGC 平台计费统计服务启动类
 *
 * <p>核心职责：
 * <ul>
 *   <li>消费 RabbitMQ 计费事件，记录用量</li>
 *   <li>多策略计费计算（Token/次数/资源消耗）</li>
 *   <li>多租户配额管理（租户/子账户/团队）</li>
 *   <li>调用前配额校验</li>
 *   <li>账单查询与用量明细</li>
 * </ul>
 */
@SpringBootApplication
@EnableDiscoveryClient
public class AigcBillingApplication {

    public static void main(String[] args) {
        SpringApplication.run(AigcBillingApplication.class, args);
    }
}
