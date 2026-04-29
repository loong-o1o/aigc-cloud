package com.aigc.task.service;

import com.aigc.base.enums.TaskStatus;
import com.aigc.task.dto.TaskStatusEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SSE 推送服务
 *
 * <p>使用 {@link Sinks.Many} 实现响应式多播：
 * <ul>
 *   <li>同一 taskId 支持多个订阅者（多端同时查看）</li>
 *   <li>支持背压（onBackpressureBuffer）</li>
 *   <li>任务完成后自动关闭连接</li>
 *   <li>心跳机制防止连接超时</li>
 * </ul>
 */
@Slf4j
@Service
public class TaskSseService {

    /** taskId → Sink 映射 */
    private final ConcurrentHashMap<String, Sinks.Many<TaskStatusEvent>> sinkMap = new ConcurrentHashMap<>();

    /** 心跳间隔 */
    private static final Duration HEARTBEAT_INTERVAL = Duration.ofSeconds(30);

    /**
     * 订阅任务状态 SSE 流
     *
     * @param taskId 任务 ID
     * @return SSE 事件流（含心跳）
     */
    public Flux<ServerSentEvent<TaskStatusEvent>> subscribe(String taskId) {
        Sinks.Many<TaskStatusEvent> sink = sinkMap.computeIfAbsent(taskId,
                id -> Sinks.many().multicast().onBackpressureBuffer(256, false));

        // 业务事件流
        Flux<ServerSentEvent<TaskStatusEvent>> eventFlux = sink.asFlux()
                .map(event -> ServerSentEvent.<TaskStatusEvent>builder()
                        .id(taskId + "-" + System.currentTimeMillis())
                        .event(event.getStatus())
                        .data(event)
                        .build())
                .doOnComplete(() -> {
                    log.debug("[TaskSseService] SSE stream completed for taskId={}", taskId);
                    sinkMap.remove(taskId);
                })
                .doOnCancel(() -> {
                    log.debug("[TaskSseService] SSE stream cancelled for taskId={}", taskId);
                    // 客户端断开时不立即移除 Sink，其他订阅者可能还在
                });

        // 心跳流（每30秒发送一次 comment，防止 Nginx/LB 超时断开）
        Flux<ServerSentEvent<TaskStatusEvent>> heartbeatFlux = Flux.interval(HEARTBEAT_INTERVAL)
                .map(i -> ServerSentEvent.<TaskStatusEvent>builder()
                        .comment("heartbeat")
                        .build());

        // 合并业务事件和心跳，业务事件完成时整体结束
        return Flux.merge(eventFlux, heartbeatFlux)
                .takeUntilOther(eventFlux.ignoreElements());
    }

    /**
     * 推送任务状态事件
     *
     * @param taskId 任务 ID
     * @param event  状态事件
     */
    public void pushEvent(String taskId, TaskStatusEvent event) {
        Sinks.Many<TaskStatusEvent> sink = sinkMap.get(taskId);
        if (sink == null) {
            log.debug("[TaskSseService] No subscriber for taskId={}, event dropped: {}", taskId, event.getStatus());
            return;
        }

        Sinks.EmitResult result = sink.tryEmitNext(event);
        if (result.isFailure()) {
            log.warn("[TaskSseService] Failed to emit event for taskId={}, result={}", taskId, result);
        }

        // 终态事件：关闭 SSE 连接
        if (isTerminalStatus(event.getStatus())) {
            sink.tryEmitComplete();
            sinkMap.remove(taskId);
            log.debug("[TaskSseService] SSE sink closed for taskId={}, status={}", taskId, event.getStatus());
        }
    }

    /**
     * 清理指定任务的 Sink（任务超时或异常时调用）
     */
    public void cleanup(String taskId) {
        Sinks.Many<TaskStatusEvent> sink = sinkMap.remove(taskId);
        if (sink != null) {
            sink.tryEmitComplete();
        }
    }

    /**
     * 获取当前活跃的 SSE 连接数（监控用）
     */
    public int getActiveSinkCount() {
        return sinkMap.size();
    }

    private boolean isTerminalStatus(String status) {
        if (status == null) return false;
        try {
            return TaskStatus.valueOf(status).isTerminal();
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
