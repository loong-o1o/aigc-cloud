package com.aigc.business.controller;

import com.aigc.base.result.Result;
import com.aigc.business.service.AudioCreationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * 音频（TTS）创作 Controller
 */
@RestController
@RequestMapping("/api/v1/creation/audio")
@RequiredArgsConstructor
public class AudioCreationController {

    private final AudioCreationService audioCreationService;

    @PostMapping("/tts")
    public Mono<Result<String>> submitTts(
            @RequestBody Map<String, Object> request,
            @RequestHeader(value = "X-User-Id") Long userId,
            @RequestHeader(value = "X-Tenant-Id", defaultValue = "0") Long tenantId,
            @RequestHeader(value = "X-Trace-Id", required = false) String traceId) {

        return audioCreationService.submitTtsTask(
                (String) request.get("modelId"),
                (String) request.get("text"),
                (String) request.get("voiceId"),
                request.get("speed") != null ? ((Number) request.get("speed")).doubleValue() : null,
                request.get("volume") != null ? ((Number) request.get("volume")).doubleValue() : null,
                request.get("pitch") != null ? ((Number) request.get("pitch")).intValue() : null,
                (String) request.get("format"),
                userId, tenantId, traceId
        ).map(Result::success);
    }
}
