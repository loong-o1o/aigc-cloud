package com.aigc.scheduler.job;

import com.aigc.base.result.Result;
import com.aigc.scheduler.client.ModelClient;
import com.aigc.scheduler.dto.HealthCheckResult;
import com.aigc.scheduler.service.DistributedLockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 模型健康检查任务单元测试
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class ModelHealthCheckJobTest {

    @Mock
    private ModelClient modelClient;

    @Mock
    private DistributedLockService lockService;

    @InjectMocks
    private ModelHealthCheckJob modelHealthCheckJob;

    @BeforeEach
    void setUp() {
        // 默认锁获取成功
        when(lockService.executeWithLock(anyString(), any(Runnable.class)))
                .thenAnswer(invocation -> {
                    Runnable task = invocation.getArgument(1);
                    task.run();
                    return true;
                });
    }

    @Test
    @DisplayName("全量健康检查 - 所有模型健康")
    void checkAllModels_AllHealthy() {
        // Given
        List<String> modelIds = Arrays.asList("model-001", "model-002", "model-003");
        when(modelClient.listEnabledModels()).thenReturn(Result.success(modelIds));

        for (String modelId : modelIds) {
            HealthCheckResult healthResult = HealthCheckResult.healthy(modelId, 100L);
            when(modelClient.checkModelHealth(modelId)).thenReturn(Result.success(healthResult));
            when(modelClient.updateHealthStatus(eq(modelId), eq(true), anyLong())).thenReturn(Result.success(null));
        }

        // When
        modelHealthCheckJob.checkAllModels(null);

        // Then
        verify(modelClient).listEnabledModels();
        verify(modelClient, times(3)).checkModelHealth(anyString());
        verify(modelClient, times(3)).updateHealthStatus(anyString(), eq(true), anyLong());
    }

    @Test
    @DisplayName("全量健康检查 - 部分模型不健康")
    void checkAllModels_SomeUnhealthy() {
        // Given
        List<String> modelIds = Arrays.asList("model-001", "model-002");
        when(modelClient.listEnabledModels()).thenReturn(Result.success(modelIds));

        // model-001 健康
        HealthCheckResult healthyResult = HealthCheckResult.healthy("model-001", 100L);
        when(modelClient.checkModelHealth("model-001")).thenReturn(Result.success(healthyResult));
        when(modelClient.updateHealthStatus("model-001", true, 100L)).thenReturn(Result.success(null));

        // model-002 不健康
        HealthCheckResult unhealthyResult = HealthCheckResult.unhealthy("model-002", "Connection timeout");
        when(modelClient.checkModelHealth("model-002")).thenReturn(Result.success(unhealthyResult));
        when(modelClient.updateHealthStatus("model-002", false, 0L)).thenReturn(Result.success(null));

        // When
        modelHealthCheckJob.checkAllModels(null);

        // Then
        verify(modelClient).listEnabledModels();
        verify(modelClient, times(2)).checkModelHealth(anyString());
    }

    @Test
    @DisplayName("全量健康检查 - 无模型需要检查")
    void checkAllModels_NoModels() {
        // Given
        when(modelClient.listEnabledModels()).thenReturn(Result.success(Collections.emptyList()));

        // When
        modelHealthCheckJob.checkAllModels(null);

        // Then
        verify(modelClient).listEnabledModels();
        verify(modelClient, never()).checkModelHealth(anyString());
    }

    @Test
    @DisplayName("熔断探测 - 成功恢复")
    void probeCircuitBreaker_Recovered() {
        // Given
        List<String> circuitBreakerModels = Arrays.asList("model-001", "model-002");
        when(modelClient.listCircuitBreakerOpenModels()).thenReturn(Result.success(circuitBreakerModels));

        // 两个模型都恢复
        for (String modelId : circuitBreakerModels) {
            HealthCheckResult healthResult = HealthCheckResult.healthy(modelId, 150L);
            when(modelClient.probeCircuitBreaker(modelId)).thenReturn(Result.success(healthResult));
        }

        // When
        modelHealthCheckJob.probeCircuitBreaker(null);

        // Then
        verify(modelClient).listCircuitBreakerOpenModels();
        verify(modelClient, times(2)).probeCircuitBreaker(anyString());
    }

    @Test
    @DisplayName("熔断探测 - 部分恢复")
    void probeCircuitBreaker_PartialRecovery() {
        // Given
        List<String> circuitBreakerModels = Arrays.asList("model-001", "model-002");
        when(modelClient.listCircuitBreakerOpenModels()).thenReturn(Result.success(circuitBreakerModels));

        // model-001 恢复
        HealthCheckResult recoveredResult = HealthCheckResult.healthy("model-001", 100L);
        when(modelClient.probeCircuitBreaker("model-001")).thenReturn(Result.success(recoveredResult));

        // model-002 仍然熔断
        HealthCheckResult stillOpenResult = HealthCheckResult.unhealthy("model-002", "Still unavailable");
        when(modelClient.probeCircuitBreaker("model-002")).thenReturn(Result.success(stillOpenResult));

        // When
        modelHealthCheckJob.probeCircuitBreaker(null);

        // Then
        verify(modelClient).listCircuitBreakerOpenModels();
        verify(modelClient, times(2)).probeCircuitBreaker(anyString());
    }

    @Test
    @DisplayName("熔断探测 - 无熔断模型")
    void probeCircuitBreaker_NoCircuitBreakerModels() {
        // Given
        when(modelClient.listCircuitBreakerOpenModels()).thenReturn(Result.success(Collections.emptyList()));

        // When
        modelHealthCheckJob.probeCircuitBreaker(null);

        // Then
        verify(modelClient).listCircuitBreakerOpenModels();
        verify(modelClient, never()).probeCircuitBreaker(anyString());
    }

    @Test
    @DisplayName("健康检查 - 锁被占用时跳过")
    void checkAllModels_SkipWhenLockHeld() {
        // Given
        when(lockService.executeWithLock(anyString(), any(Runnable.class))).thenReturn(false);

        // When
        modelHealthCheckJob.checkAllModels(null);

        // Then
        verify(modelClient, never()).listEnabledModels();
    }
}
