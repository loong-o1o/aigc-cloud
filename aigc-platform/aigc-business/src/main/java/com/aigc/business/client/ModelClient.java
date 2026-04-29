package com.aigc.business.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * aigc-model 服务客户端
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ModelClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${aigc.services.model:aigc-model}")
    private String modelService;

    /**
     * 文本生成（流式）
     */
    public Flux<String> generateTextStream(Map<String, Object> request) {
        return buildClient()
                .post()
                .uri("/internal/model/text/stream")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToFlux(String.class)
                .doOnError(e -> log.error("[ModelClient] generateTextStream error", e));
    }

    /**
     * 提交图像生成任务
     */
    public Mono<String> submitImageTask(Map<String, Object> request) {
        return buildClient()
                .post()
                .uri("/internal/model/image/submit")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(Map.class)
                .map(resp -> resp.getOrDefault("data", "").toString());
    }

    /**
     * 提交视频生成任务
     */
    public Mono<String> submitVideoTask(Map<String, Object> request) {
        return buildClient()
                .post()
                .uri("/internal/model/video/submit")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(Map.class)
                .map(resp -> resp.getOrDefault("data", "").toString());
    }

    /**
     * 提交 TTS 任务
     */
    public Mono<String> submitAudioTask(Map<String, Object> request) {
        return buildClient()
                .post()
                .uri("/internal/model/audio/tts")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(Map.class)
                .map(resp -> resp.getOrDefault("data", "").toString());
    }

    private WebClient buildClient() {
        return webClientBuilder.baseUrl("lb://" + modelService).build();
    }
}
