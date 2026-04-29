package com.aigc.model.service;

import com.aigc.model.document.ModelCallLog;
import com.aigc.model.domain.ModelInstance;
import com.aigc.model.dto.UnifiedTextRequest;
import com.aigc.model.error.ModelErrorTranslator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Instant;

/**
 * 模型调用日志服务
 *
 * <p>异步写入 MongoDB，不阻塞主调用流程。
 * 使用 {@code .subscribeOn(Schedulers.boundedElastic())} 在独立线程池执行。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelCallLogService {

    private final ReactiveMongoTemplate mongoTemplate;
    private final ModelErrorTranslator errorTranslator;

    /**
     * 记录调用成功日志
     */
    public Mono<Void> recordSuccess(UnifiedTextRequest request, ModelInstance instance, long latencyMs) {
        ModelCallLog callLog = ModelCallLog.builder()
                .traceId(request.getTraceId())
                .taskId(null)
                .userId(request.getUserId())
                .tenantId(request.getTenantId())
                .modelId(instance.getModelId())
                .provider(instance.getProvider())
                .modelType("TEXT")
                .responseStatus("SUCCESS")
                .latencyMs(latencyMs)
                .createdAt(Instant.now())
                .build();

        return mongoTemplate.insert(callLog)
                .subscribeOn(Schedulers.boundedElastic())
                .doOnError(e -> log.error("[ModelCallLogService] Failed to record success log", e))
                .then();
    }

    /**
     * 记录调用失败日志
     */
    public Mono<Void> recordError(UnifiedTextRequest request, ModelInstance instance,
                                   Throwable error, long latencyMs) {
        ModelErrorTranslator.ModelErrorInfo errorInfo =
                errorTranslator.translate(instance.getProvider(), error);

        ModelCallLog callLog = ModelCallLog.builder()
                .traceId(request.getTraceId())
                .userId(request.getUserId())
                .tenantId(request.getTenantId())
                .modelId(instance.getModelId())
                .provider(instance.getProvider())
                .modelType("TEXT")
                .responseStatus("FAILED")
                .latencyMs(latencyMs)
                .rawError(errorInfo.getRawError())
                .friendlyError(errorInfo.getFriendlyMessage())
                .retryable(errorInfo.isRetryable())
                .createdAt(Instant.now())
                .build();

        return mongoTemplate.insert(callLog)
                .subscribeOn(Schedulers.boundedElastic())
                .doOnError(e -> log.error("[ModelCallLogService] Failed to record error log", e))
                .then();
    }
}
