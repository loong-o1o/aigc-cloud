package com.aigc.business.service;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.exception.BillingException;
import com.aigc.business.client.BillingClient;
import com.aigc.business.client.TaskClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

/**
 * 音频（TTS）创作服务
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AudioCreationService {

    private final TaskClient taskClient;
    private final BillingClient billingClient;

    public Mono<String> submitTtsTask(String modelId, String text, String voiceId,
                                       Double speed, Double volume, Integer pitch, String format,
                                       Long userId, Long tenantId, String traceId) {
        // 按字符数估算资源消耗
        int charCount = text != null ? text.length() : 0;

        return billingClient.checkQuota(userId, tenantId, "AUDIO", charCount)
                .flatMap(allowed -> {
                    if (!allowed) {
                        return Mono.error(new BillingException(ErrorCode.QUOTA_LIMIT,
                                "音频生成配额已用尽，请升级套餐", null));
                    }

                    Map<String, Object> params = new HashMap<>();
                    params.put("text", text);
                    params.put("voiceId", voiceId);
                    params.put("speed", speed != null ? speed : 1.0);
                    params.put("volume", volume != null ? volume : 1.0);
                    params.put("pitch", pitch != null ? pitch : 0);
                    params.put("format", format != null ? format : "mp3");

                    Map<String, Object> request = new HashMap<>();
                    request.put("taskType", "AUDIO");
                    request.put("modelId", modelId);
                    request.put("userId", userId);
                    request.put("tenantId", tenantId);
                    request.put("traceId", traceId);
                    request.put("params", params);

                    return taskClient.createTask(request);
                });
    }
}
