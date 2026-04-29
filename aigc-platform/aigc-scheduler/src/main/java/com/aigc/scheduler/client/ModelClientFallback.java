package com.aigc.scheduler.client;

import com.aigc.base.result.Result;
import com.aigc.scheduler.dto.HealthCheckResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * ModelClient 降级实现
 */
@Slf4j
@Component
public class ModelClientFallback implements ModelClient {

    @Override
    public Result<List<String>> listEnabledModels() {
        log.warn("ModelClient.listEnabledModels 降级");
        return Result.success(Collections.emptyList());
    }

    @Override
    public Result<HealthCheckResult> checkModelHealth(String modelId) {
        log.warn("ModelClient.checkModelHealth 降级, modelId={}", modelId);
        return Result.success(null);
    }

    @Override
    public Result<List<String>> listCircuitBreakerOpenModels() {
        log.warn("ModelClient.listCircuitBreakerOpenModels 降级");
        return Result.success(Collections.emptyList());
    }

    @Override
    public Result<HealthCheckResult> probeCircuitBreaker(String modelId) {
        log.warn("ModelClient.probeCircuitBreaker 降级, modelId={}", modelId);
        return Result.success(null);
    }

    @Override
    public Result<Void> updateHealthStatus(String modelId, boolean healthy, long latencyMs) {
        log.warn("ModelClient.updateHealthStatus 降级, modelId={}, healthy={}, latencyMs={}", modelId, healthy, latencyMs);
        return Result.success(null);
    }

    @Override
    public Result<ModelStatistics> getModelStatistics(String modelId) {
        log.warn("ModelClient.getModelStatistics 降级, modelId={}", modelId);
        return Result.success(null);
    }
}
