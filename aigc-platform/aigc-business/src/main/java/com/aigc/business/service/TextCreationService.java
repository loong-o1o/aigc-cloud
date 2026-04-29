package com.aigc.business.service;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.exception.BillingException;
import com.aigc.business.client.BillingClient;
import com.aigc.business.client.ModelClient;
import com.aigc.business.domain.Works;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 文本创作服务
 *
 * <p>编排流程：
 * <ol>
 *   <li>配额校验（BillingClient）</li>
 *   <li>调用 aigc-model 流式生成（ModelClient）</li>
 *   <li>流式返回 SSE 给客户端</li>
 *   <li>生成完成后保存作品（WorksService）</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TextCreationService {

    private final ModelClient modelClient;
    private final BillingClient billingClient;
    private final WorksService worksService;

    /**
     * 文本生成（流式 SSE）
     *
     * @param modelId      模型 ID
     * @param prompt       用户提示词
     * @param systemPrompt 系统提示词
     * @param temperature  温度参数
     * @param maxTokens    最大 Token 数
     * @param userId       用户 ID
     * @param tenantId     租户 ID
     * @param traceId      链路追踪 ID
     * @return SSE 事件流
     */
    public Flux<ServerSentEvent<String>> generateTextStream(
            String modelId, String prompt, String systemPrompt,
            Double temperature, Integer maxTokens,
            Long userId, Long tenantId, String traceId) {

        // 1. 配额校验（预估 Token 数）
        int estimatedTokens = prompt != null ? prompt.length() / 2 : 100;

        return billingClient.checkQuota(userId, tenantId, "TEXT", estimatedTokens)
                .flatMapMany(allowed -> {
                    if (!allowed) {
                        return Flux.error(new BillingException(ErrorCode.QUOTA_LIMIT,
                                "Token 配额已用尽，请升级套餐", null));
                    }

                    // 2. 构建请求
                    Map<String, Object> request = new HashMap<>();
                    request.put("modelId", modelId);
                    request.put("prompt", prompt);
                    request.put("systemPrompt", systemPrompt);
                    request.put("temperature", temperature != null ? temperature : 0.7);
                    request.put("maxTokens", maxTokens);
                    request.put("stream", true);
                    request.put("userId", userId);
                    request.put("tenantId", tenantId);
                    request.put("traceId", traceId);

                    // 3. 流式调用，累积完整内容用于保存作品
                    AtomicReference<StringBuilder> contentBuilder = new AtomicReference<>(new StringBuilder());

                    return modelClient.generateTextStream(request)
                            .filter(token -> token != null && !token.isEmpty())
                            .map(token -> {
                                contentBuilder.get().append(token);
                                return ServerSentEvent.<String>builder()
                                        .event("token")
                                        .data(token)
                                        .build();
                            })
                            .doOnComplete(() -> {
                                // 4. 生成完成后异步保存作品
                                String fullContent = contentBuilder.get().toString();
                                if (!fullContent.isBlank()) {
                                    Works works = new Works();
                                    works.setUserId(userId);
                                    works.setTenantId(tenantId);
                                    works.setWorkType("TEXT");
                                    works.setContent(fullContent);
                                    works.setModelId(modelId);
                                    works.setPrompt(prompt);
                                    works.setTitle(prompt != null && prompt.length() > 20
                                            ? prompt.substring(0, 20) + "..." : prompt);
                                    worksService.saveWorks(works).subscribe();
                                }
                            })
                            .concatWith(Flux.just(ServerSentEvent.<String>builder()
                                    .event("done")
                                    .data("[DONE]")
                                    .build()));
                });
    }

    /**
     * 多轮对话（流式 SSE）
     */
    public Flux<ServerSentEvent<String>> chat(
            String modelId, List<Map<String, String>> messages,
            String systemPrompt, Double temperature, Integer maxTokens,
            Long userId, Long tenantId, String traceId) {

        int estimatedTokens = messages.stream()
                .mapToInt(m -> m.getOrDefault("content", "").length() / 2)
                .sum();

        return billingClient.checkQuota(userId, tenantId, "TEXT", estimatedTokens)
                .flatMapMany(allowed -> {
                    if (!allowed) {
                        return Flux.error(new BillingException(ErrorCode.QUOTA_LIMIT,
                                "Token 配额已用尽，请升级套餐", null));
                    }

                    Map<String, Object> request = new HashMap<>();
                    request.put("modelId", modelId);
                    request.put("messages", messages);
                    request.put("systemPrompt", systemPrompt);
                    request.put("temperature", temperature != null ? temperature : 0.7);
                    request.put("maxTokens", maxTokens);
                    request.put("stream", true);
                    request.put("userId", userId);
                    request.put("tenantId", tenantId);
                    request.put("traceId", traceId);

                    return modelClient.generateTextStream(request)
                            .filter(token -> token != null && !token.isEmpty())
                            .map(token -> ServerSentEvent.<String>builder()
                                    .event("token")
                                    .data(token)
                                    .build())
                            .concatWith(Flux.just(ServerSentEvent.<String>builder()
                                    .event("done").data("[DONE]").build()));
                });
    }
}
