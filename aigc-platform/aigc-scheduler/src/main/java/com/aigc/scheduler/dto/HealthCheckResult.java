package com.aigc.scheduler.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 模型健康检查结果
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HealthCheckResult {

    /**
     * 模型ID
     */
    private String modelId;

    /**
     * 是否健康
     */
    private boolean healthy;

    /**
     * 响应延迟（毫秒）
     */
    private long latencyMs;

    /**
     * 错误信息（如果不健康）
     */
    private String errorMessage;

    /**
     * 检查时间
     */
    private LocalDateTime checkTime;

    /**
     * 连续失败次数
     */
    private int consecutiveFailures;

    /**
     * 是否处于熔断状态
     */
    private boolean circuitBreakerOpen;

    /**
     * 创建健康结果
     */
    public static HealthCheckResult healthy(String modelId, long latencyMs) {
        return HealthCheckResult.builder()
                .modelId(modelId)
                .healthy(true)
                .latencyMs(latencyMs)
                .checkTime(LocalDateTime.now())
                .consecutiveFailures(0)
                .circuitBreakerOpen(false)
                .build();
    }

    /**
     * 创建不健康结果
     */
    public static HealthCheckResult unhealthy(String modelId, String errorMessage) {
        return HealthCheckResult.builder()
                .modelId(modelId)
                .healthy(false)
                .errorMessage(errorMessage)
                .checkTime(LocalDateTime.now())
                .build();
    }
}
