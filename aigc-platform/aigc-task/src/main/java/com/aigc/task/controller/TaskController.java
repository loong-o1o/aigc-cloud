package com.aigc.task.controller;

import com.aigc.base.result.Result;
import com.aigc.task.dto.CreateTaskRequest;
import com.aigc.task.dto.TaskStatusEvent;
import com.aigc.task.dto.TaskStatusResponse;
import com.aigc.task.service.TaskService;
import com.aigc.task.service.TaskSseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * 任务服务对外 REST API
 *
 * <p>供 aigc-business 和 aigc-gateway 路由后的客户端调用。
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/task")
@RequiredArgsConstructor
public class TaskController {

    private final TaskService taskService;
    private final TaskSseService sseService;

    /**
     * 创建任务（由 aigc-business 调用）
     *
     * @return 全局唯一 taskId
     */
    @PostMapping
    public Mono<Result<String>> createTask(
            @RequestBody CreateTaskRequest request,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-Tenant-Id", required = false) Long tenantId,
            @RequestHeader(value = "X-Trace-Id", required = false) String traceId) {

        // 从 Header 注入用户信息（由网关解析 JWT 后注入）
        if (userId != null) request.setUserId(userId);
        if (tenantId != null) request.setTenantId(tenantId);
        if (traceId != null) request.setTraceId(traceId);

        return taskService.createTask(request)
                .map(Result::success);
    }

    /**
     * 查询任务状态
     */
    @GetMapping("/{taskId}/status")
    public Mono<Result<TaskStatusResponse>> getTaskStatus(
            @PathVariable String taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        return taskService.getTaskStatus(taskId, userId != null ? userId : 0L)
                .map(Result::success);
    }

    /**
     * 订阅任务状态 SSE 流
     *
     * <p>客户端通过 EventSource 连接此接口，实时接收任务状态推送。
     * 连接断开后可重新连接，服务端会补发最新状态。
     */
    @GetMapping(value = "/{taskId}/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<TaskStatusEvent>> subscribeTaskStatus(
            @PathVariable String taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        log.debug("[TaskController] SSE subscribe: taskId={}, userId={}", taskId, userId);
        return sseService.subscribe(taskId);
    }

    /**
     * 取消任务
     */
    @DeleteMapping("/{taskId}")
    public Mono<Result<Void>> cancelTask(
            @PathVariable String taskId,
            @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        return taskService.cancelTask(taskId, userId != null ? userId : 0L)
                .thenReturn(Result.<Void>success(null));
    }
}
