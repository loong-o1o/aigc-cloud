package com.aigc.business.controller;

import com.aigc.business.service.TextCreationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.Map;

/**
 * 文本创作 Controller
 */
@RestController
@RequestMapping("/api/v1/creation/text")
@RequiredArgsConstructor
public class TextCreationController {

    private final TextCreationService textCreationService;

    /**
     * 文本生成（流式 SSE）
     */
    @PostMapping(value = "/generate", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> generateText(
            @RequestBody Map<String, Object> request,
            @RequestHeader(value = "X-User-Id") Long userId,
            @RequestHeader(value = "X-Tenant-Id", defaultValue = "0") Long tenantId,
            @RequestHeader(value = "X-Trace-Id", required = false) String traceId) {

        return textCreationService.generateTextStream(
                (String) request.get("modelId"),
                (String) request.get("prompt"),
                (String) request.get("systemPrompt"),
                request.get("temperature") != null ? ((Number) request.get("temperature")).doubleValue() : null,
                request.get("maxTokens") != null ? ((Number) request.get("maxTokens")).intValue() : null,
                userId, tenantId, traceId
        );
    }

    /**
     * 多轮对话（流式 SSE）
     */
    @PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<String>> chat(
            @RequestBody Map<String, Object> request,
            @RequestHeader(value = "X-User-Id") Long userId,
            @RequestHeader(value = "X-Tenant-Id", defaultValue = "0") Long tenantId,
            @RequestHeader(value = "X-Trace-Id", required = false) String traceId) {

        @SuppressWarnings("unchecked")
        List<Map<String, String>> messages = (List<Map<String, String>>) request.get("messages");

        return textCreationService.chat(
                (String) request.get("modelId"),
                messages,
                (String) request.get("systemPrompt"),
                request.get("temperature") != null ? ((Number) request.get("temperature")).doubleValue() : null,
                request.get("maxTokens") != null ? ((Number) request.get("maxTokens")).intValue() : null,
                userId, tenantId, traceId
        );
    }
}
