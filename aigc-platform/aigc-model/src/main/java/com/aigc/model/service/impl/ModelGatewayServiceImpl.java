package com.aigc.model.service.impl;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.exception.ModelException;
import com.aigc.model.adapter.ModelAdapter;
import com.aigc.model.adapter.ModelAdapterFactory;
import com.aigc.model.domain.ModelConfig;
import com.aigc.model.domain.ModelInstance;
import com.aigc.model.dto.*;
import com.aigc.model.service.ModelCallLogService;
import com.aigc.model.service.ModelConfigService;
import com.aigc.model.service.ModelGatewayService;
import com.aigc.model.service.ModelRouterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.time.Instant;

/**
 * 模型网关服务实现
 *
 * <p>核心调用流水线：
 * <ol>
 *   <li>路由选择（ModelRouterService）</li>
 *   <li>配置加载（ModelConfigService）</li>
 *   <li>适配器获取（ModelAdapterFactory）</li>
 *   <li>参数转换（adapter.convertRequest）</li>
 *   <li>WebClient 调用（含重试）</li>
 *   <li>响应转换（adapter.convertResponse）</li>
 *   <li>异步日志记录（ModelCallLogService）</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelGatewayServiceImpl implements ModelGatewayService {

    private final ModelRouterService routerService;
    private final ModelConfigService configService;
    private final ModelAdapterFactory adapterFactory;
    private final ModelCallLogService callLogService;

    @Override
    public Flux<String> generateTextStream(UnifiedTextRequest request) {
        Instant startTime = Instant.now();

        return routerService.selectInstance(request.getModelId())
                .flatMapMany(instance ->
                        configService.getModelConfig(instance.getModelId())
                                .flatMapMany(config -> {
                                    ModelAdapter adapter = adapterFactory.getAdapter(config.getProvider());
                                    Object vendorRequest = adapter.convertRequest(request, config);

                                    return adapter.callTextStream(vendorRequest, config)
                                            .retryWhen(buildRetrySpec(config.getMaxRetries()))
                                            .timeout(Duration.ofSeconds(config.getTimeoutSeconds()))
                                            .doOnComplete(() -> {
                                                long latencyMs = Duration.between(startTime, Instant.now()).toMillis();
                                                callLogService.recordSuccess(request, instance, latencyMs)
                                                        .subscribe();
                                                routerService.recordSuccess(instance.getInstanceId());
                                            })
                                            .doOnError(e -> {
                                                long latencyMs = Duration.between(startTime, Instant.now()).toMillis();
                                                callLogService.recordError(request, instance, e, latencyMs)
                                                        .subscribe();
                                                routerService.recordFailure(instance.getInstanceId());
                                            });
                                })
                                .onErrorResume(e -> tryFallback(e, request, instance, startTime))
                );
    }

    @Override
    public Mono<UnifiedResponse> generateText(UnifiedTextRequest request) {
        Instant startTime = Instant.now();

        return routerService.selectInstance(request.getModelId())
                .flatMap(instance ->
                        configService.getModelConfig(instance.getModelId())
                                .flatMap(config -> {
                                    ModelAdapter adapter = adapterFactory.getAdapter(config.getProvider());
                                    Object vendorRequest = adapter.convertRequest(request, config);

                                    return adapter.callText(vendorRequest, config)
                                            .map(vendorResponse -> adapter.convertTextResponse(vendorResponse))
                                            .retryWhen(buildRetrySpec(config.getMaxRetries()))
                                            .timeout(Duration.ofSeconds(config.getTimeoutSeconds()))
                                            .doOnSuccess(resp -> {
                                                long latencyMs = Duration.between(startTime, Instant.now()).toMillis();
                                                callLogService.recordSuccess(request, instance, latencyMs)
                                                        .subscribe();
                                                routerService.recordSuccess(instance.getInstanceId());
                                            })
                                            .doOnError(e -> {
                                                routerService.recordFailure(instance.getInstanceId());
                                            });
                                })
                );
    }

    @Override
    public Mono<String> submitImageTask(UnifiedImageRequest request) {
        return routerService.selectInstance(request.getModelId())
                .flatMap(instance ->
                        configService.getModelConfig(instance.getModelId())
                                .flatMap(config -> {
                                    ModelAdapter adapter = adapterFactory.getAdapter(config.getProvider());
                                    Object vendorRequest = adapter.convertImageRequest(request, config);

                                    return adapter.submitImageTask(vendorRequest, config)
                                            .timeout(Duration.ofSeconds(config.getTimeoutSeconds()))
                                            .doOnSuccess(taskId -> routerService.recordSuccess(instance.getInstanceId()))
                                            .doOnError(e -> routerService.recordFailure(instance.getInstanceId()));
                                })
                );
    }

    @Override
    public Mono<String> submitVideoTask(UnifiedVideoRequest request) {
        return routerService.selectInstance(request.getModelId())
                .flatMap(instance ->
                        configService.getModelConfig(instance.getModelId())
                                .flatMap(config -> {
                                    ModelAdapter adapter = adapterFactory.getAdapter(config.getProvider());
                                    Object vendorRequest = adapter.convertVideoRequest(request, config);

                                    return adapter.submitVideoTask(vendorRequest, config)
                                            .timeout(Duration.ofSeconds(config.getTimeoutSeconds()))
                                            .doOnSuccess(taskId -> routerService.recordSuccess(instance.getInstanceId()))
                                            .doOnError(e -> routerService.recordFailure(instance.getInstanceId()));
                                })
                );
    }

    @Override
    public Mono<byte[]> generateAudio(UnifiedAudioRequest request) {
        return routerService.selectInstance(request.getModelId())
                .flatMap(instance ->
                        configService.getModelConfig(instance.getModelId())
                                .flatMap(config -> {
                                    ModelAdapter adapter = adapterFactory.getAdapter(config.getProvider());
                                    Object vendorRequest = adapter.convertAudioRequest(request, config);

                                    return adapter.callAudio(vendorRequest, config)
                                            .timeout(Duration.ofSeconds(config.getTimeoutSeconds()))
                                            .doOnSuccess(bytes -> routerService.recordSuccess(instance.getInstanceId()))
                                            .doOnError(e -> routerService.recordFailure(instance.getInstanceId()));
                                })
                );
    }

    @Override
    public Mono<ThirdPartyTaskStatus> queryTaskStatus(String provider, String thirdPartyTaskId) {
        ModelAdapter adapter = adapterFactory.getAdapter(provider);
        return adapter.queryTaskStatus(thirdPartyTaskId);
    }

    /**
     * 构建重试策略：指数退避，仅重试可重试的错误
     */
    private Retry buildRetrySpec(int maxRetries) {
        return Retry.backoff(maxRetries, Duration.ofSeconds(1))
                .maxBackoff(Duration.ofSeconds(10))
                .filter(this::isRetryable)
                .doBeforeRetry(signal ->
                        log.warn("[ModelGateway] Retrying attempt {}: {}",
                                signal.totalRetries() + 1, signal.failure().getMessage())
                );
    }

    /**
     * 判断错误是否可重试
     *
     * <p>网络超时、服务暂时不可用（503）可重试；
     * 参数错误（400）、认证失败（401）、内容违规不可重试。
     */
    private boolean isRetryable(Throwable e) {
        if (e instanceof WebClientResponseException wce) {
            int status = wce.getStatusCode().value();
            // 429（限流）、500、502、503、504 可重试
            return status == 429 || status >= 500;
        }
        // 超时、连接异常可重试
        return e instanceof java.util.concurrent.TimeoutException
                || e instanceof java.net.ConnectException;
    }

    /**
     * 尝试切换备用模型
     */
    private Flux<String> tryFallback(Throwable e, UnifiedTextRequest request,
                                      ModelInstance failedInstance, Instant startTime) {
        String fallbackModelId = failedInstance.getFallbackModelId();
        if (fallbackModelId == null || fallbackModelId.isBlank()) {
            log.error("[ModelGateway] No fallback model configured for: {}", failedInstance.getModelId());
            return Flux.error(new ModelException(ErrorCode.MODEL_UNAVAILABLE,
                    "模型服务暂不可用，请稍后重试", e.getMessage()));
        }

        log.warn("[ModelGateway] Switching to fallback model: {} -> {}", failedInstance.getModelId(), fallbackModelId);
        UnifiedTextRequest fallbackRequest = UnifiedTextRequest.builder()
                .modelId(fallbackModelId)
                .prompt(request.getPrompt())
                .messages(request.getMessages())
                .systemPrompt(request.getSystemPrompt())
                .temperature(request.getTemperature())
                .maxTokens(request.getMaxTokens())
                .stream(request.getStream())
                .traceId(request.getTraceId())
                .userId(request.getUserId())
                .tenantId(request.getTenantId())
                .build();

        return generateTextStream(fallbackRequest);
    }
}
