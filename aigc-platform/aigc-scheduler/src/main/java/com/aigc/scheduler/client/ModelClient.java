package com.aigc.scheduler.client;

import com.aigc.base.result.Result;
import com.aigc.scheduler.dto.HealthCheckResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

/**
 * 模型服务Feign客户端
 * <p>
 * 调用aigc-model服务，执行模型健康检查相关操作。
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@FeignClient(name = "aigc-model", path = "/internal/model", fallback = ModelClientFallback.class)
public interface ModelClient {

    /**
     * 获取所有启用的模型ID列表
     *
     * @return 模型ID列表
     */
    @GetMapping("/list/enabled")
    Result<List<String>> listEnabledModels();

    /**
     * 执行单个模型健康检查
     * <p>
     * 向模型发送探测请求，检查其可用性和响应时间。
     *
     * @param modelId 模型ID
     * @return 健康检查结果
     */
    @PostMapping("/health-check/{modelId}")
    Result<HealthCheckResult> checkModelHealth(@PathVariable("modelId") String modelId);

    /**
     * 获取熔断中的模型列表
     * <p>
     * 返回当前处于熔断状态的模型ID列表。
     *
     * @return 熔断模型ID列表
     */
    @GetMapping("/circuit-breaker/open")
    Result<List<String>> listCircuitBreakerOpenModels();

    /**
     * 探测熔断模型
     * <p>
     * 对处于熔断状态的模型发送探测请求，检查是否可以恢复。
     *
     * @param modelId 模型ID
     * @return 探测结果
     */
    @PostMapping("/circuit-breaker/probe/{modelId}")
    Result<HealthCheckResult> probeCircuitBreaker(@PathVariable("modelId") String modelId);

    /**
     * 更新模型健康状态
     * <p>
     * 根据健康检查结果更新模型的健康状态。
     *
     * @param modelId 模型 ID
     * @param healthy 是否健康
     * @param latencyMs 响应延迟（毫秒）
     * @return 操作结果
     */
    @PostMapping("/health-status/{modelId}")
    Result<Void> updateHealthStatus(
            @PathVariable("modelId") String modelId,
            @RequestParam("healthy") boolean healthy,
            @RequestParam("latencyMs") long latencyMs
    );

    /**
     * 获取模型调用统计
     * <p>
     * 获取指定模型的调用统计信息。
     *
     * @param modelId 模型ID
     * @return 调用统计
     */
    @GetMapping("/statistics/{modelId}")
    Result<ModelStatistics> getModelStatistics(@PathVariable("modelId") String modelId);

    /**
     * 模型调用统计
     */
    record ModelStatistics(
            String modelId,
            long totalCalls,
            long successCalls,
            long failedCalls,
            double avgLatencyMs,
            double successRate
    ) {}
}
