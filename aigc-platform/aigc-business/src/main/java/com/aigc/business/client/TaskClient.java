package com.aigc.business.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * aigc-task 服务客户端
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${aigc.services.task:aigc-task}")
    private String taskService;

    /**
     * 创建任务
     */
    public Mono<String> createTask(Map<String, Object> request) {
        return buildClient()
                .post()
                .uri("/api/v1/task")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(Map.class)
                .map(resp -> resp.getOrDefault("data", "").toString());
    }

    /**
     * 订阅任务 SSE 状态流（透传给客户端）
     */
    public Flux<ServerSentEvent<Map>> subscribeTaskStatus(String taskId, String userId) {
        return buildClient()
                .get()
                .uri("/api/v1/task/{taskId}/sse", taskId)
                .header("X-User-Id", userId)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .retrieve()
                .bodyToFlux(ServerSentEvent.class)
                .cast(ServerSentEvent.class)
                .map(sse -> (ServerSentEvent<Map>) sse)
                .doOnError(e -> log.error("[TaskClient] SSE subscribe error: taskId={}", taskId, e));
    }

    /**
     * 取消任务
     */
    public Mono<Void> cancelTask(String taskId, String userId) {
        return buildClient()
                .delete()
                .uri("/api/v1/task/{taskId}", taskId)
                .header("X-User-Id", userId)
                .retrieve()
                .bodyToMono(Void.class);
    }

    private WebClient buildClient() {
        return webClientBuilder.baseUrl("lb://" + taskService).build();
    }
}
