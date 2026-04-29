package com.aigc.business.service;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.exception.BillingException;
import com.aigc.business.client.BillingClient;
import com.aigc.business.client.TaskClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

/**
 * 图像创作服务
 *
 * <p>编排流程：
 * <ol>
 *   <li>配额校验</li>
 *   <li>通过 TaskClient 创建异步任务（aigc-task 负责调用 aigc-model）</li>
 *   <li>返回 taskId</li>
 *   <li>客户端通过 SSE 订阅任务状态</li>
 * </ol>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ImageCreationService {

    private final TaskClient taskClient;
    private final BillingClient billingClient;

    /**
     * 提交图像生成任务
     *
     * @return taskId
     */
    public Mono<String> submitTask(String modelId, String prompt, String negativePrompt,
                                    Integer width, Integer height, Integer n, String style,
                                    Long userId, Long tenantId, String traceId) {
        return billingClient.checkQuota(userId, tenantId, "IMAGE", 0)
                .flatMap(allowed -> {
                    if (!allowed) {
                        return Mono.error(new BillingException(ErrorCode.QUOTA_LIMIT,
                                "图像生成配额已用尽，请升级套餐", null));
                    }

                    Map<String, Object> params = new HashMap<>();
                    params.put("prompt", prompt);
                    params.put("negativePrompt", negativePrompt);
                    params.put("width", width != null ? width : 1024);
                    params.put("height", height != null ? height : 1024);
                    params.put("n", n != null ? n : 1);
                    params.put("style", style);

                    Map<String, Object> request = new HashMap<>();
                    request.put("taskType", "IMAGE");
                    request.put("modelId", modelId);
                    request.put("userId", userId);
                    request.put("tenantId", tenantId);
                    request.put("traceId", traceId);
                    request.put("params", params);

                    return taskClient.createTask(request);
                });
    }

    /**
     * 订阅图像任务状态 SSE 流（透传 aigc-task 的 SSE）
     */
    public Flux<ServerSentEvent<Map>> subscribeTaskStatus(String taskId, Long userId) {
        return taskClient.subscribeTaskStatus(taskId, String.valueOf(userId));
    }
}
