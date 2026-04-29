package com.aigc.business.controller;

import com.aigc.base.result.Result;
import com.aigc.business.service.VideoCreationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * 视频创作 Controller
 */
@RestController
@RequestMapping("/api/v1/creation/video")
@RequiredArgsConstructor
public class VideoCreationController {

    private final VideoCreationService videoCreationService;

    @PostMapping("/submit")
    public Mono<Result<String>> submitTask(
            @RequestBody Map<String, Object> request,
            @RequestHeader(value = "X-User-Id") Long userId,
            @RequestHeader(value = "X-Tenant-Id", defaultValue = "0") Long tenantId,
            @RequestHeader(value = "X-Trace-Id", required = false) String traceId) {

        return videoCreationService.submitTask(
                (String) request.get("modelId"),
                (String) request.get("prompt"),
                (String) request.get("negativePrompt"),
                (String) request.get("referenceImageUrl"),
                request.get("durationSeconds") != null ? ((Number) request.get("durationSeconds")).intValue() : null,
                (String) request.get("resolution"),
                userId, tenantId, traceId
        ).map(Result::success);
    }

    @GetMapping(value = "/{taskId}/status", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Map>> subscribeStatus(
            @PathVariable String taskId,
            @RequestHeader(value = "X-User-Id") Long userId) {
        return videoCreationService.subscribeTaskStatus(taskId, userId);
    }

    @DeleteMapping("/{taskId}")
    public Mono<Result<Void>> cancelTask(
            @PathVariable String taskId,
            @RequestHeader(value = "X-User-Id") Long userId) {
        return videoCreationService.cancelTask(taskId, userId)
                .thenReturn(Result.<Void>success(null));
    }
}
