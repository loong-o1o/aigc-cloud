package com.aigc.business.controller;

import com.aigc.base.result.Result;
import com.aigc.business.service.ImageCreationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * 图像创作 Controller
 */
@RestController
@RequestMapping("/api/v1/creation/image")
@RequiredArgsConstructor
public class ImageCreationController {

    private final ImageCreationService imageCreationService;

    /** 提交图像生成任务 */
    @PostMapping("/submit")
    public Mono<Result<String>> submitTask(
            @RequestBody Map<String, Object> request,
            @RequestHeader(value = "X-User-Id") Long userId,
            @RequestHeader(value = "X-Tenant-Id", defaultValue = "0") Long tenantId,
            @RequestHeader(value = "X-Trace-Id", required = false) String traceId) {

        return imageCreationService.submitTask(
                (String) request.get("modelId"),
                (String) request.get("prompt"),
                (String) request.get("negativePrompt"),
                request.get("width") != null ? ((Number) request.get("width")).intValue() : null,
                request.get("height") != null ? ((Number) request.get("height")).intValue() : null,
                request.get("n") != null ? ((Number) request.get("n")).intValue() : null,
                (String) request.get("style"),
                userId, tenantId, traceId
        ).map(Result::success);
    }

    /** 订阅任务状态 SSE */
    @GetMapping(value = "/{taskId}/status", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<Map>> subscribeStatus(
            @PathVariable String taskId,
            @RequestHeader(value = "X-User-Id") Long userId) {
        return imageCreationService.subscribeTaskStatus(taskId, userId);
    }
}
