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
 * 视频创作服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VideoCreationService {

    private final TaskClient taskClient;
    private final BillingClient billingClient;

    public Mono<String> submitTask(String modelId, String prompt, String negativePrompt,
                                    String referenceImageUrl, Integer durationSeconds,
                                    String resolution, Long userId, Long tenantId, String traceId) {
        return billingClient.checkQuota(userId, tenantId, "VIDEO", 0)
                .flatMap(allowed -> {
                    if (!allowed) {
                        return Mono.error(new BillingException(ErrorCode.QUOTA_LIMIT,
                                "视频生成配额已用尽，请升级套餐", null));
                    }

                    Map<String, Object> params = new HashMap<>();
                    params.put("prompt", prompt);
                    params.put("negativePrompt", negativePrompt);
                    params.put("referenceImageUrl", referenceImageUrl);
                    params.put("durationSeconds", durationSeconds != null ? durationSeconds : 5);
                    params.put("resolution", resolution != null ? resolution : "1280x720");

                    Map<String, Object> request = new HashMap<>();
                    request.put("taskType", "VIDEO");
                    request.put("modelId", modelId);
                    request.put("userId", userId);
                    request.put("tenantId", tenantId);
                    request.put("traceId", traceId);
                    request.put("params", params);

                    return taskClient.createTask(request);
                });
    }

    public Flux<ServerSentEvent<Map>> subscribeTaskStatus(String taskId, Long userId) {
        return taskClient.subscribeTaskStatus(taskId, String.valueOf(userId));
    }

    public Mono<Void> cancelTask(String taskId, Long userId) {
        return taskClient.cancelTask(taskId, String.valueOf(userId));
    }
}
