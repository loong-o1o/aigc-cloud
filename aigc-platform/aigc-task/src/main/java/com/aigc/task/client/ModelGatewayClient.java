package com.aigc.task.client;

import com.aigc.task.client.dto.TaskStatusDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.Map;

/**
 * aigc-model 服务客户端
 *
 * <p>封装对 aigc-model 内部 API 的调用，
 * 通过 Nacos 服务发现 + LoadBalancer 实现负载均衡。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ModelGatewayClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${aigc.model.service-name:aigc-model}")
    private String modelServiceName;

    /**
     * 提交图像生成任务
     *
     * @return 第三方任务 ID
     */
    public Mono<String> submitImageTask(String modelId, Map<String, Object> params,
                                         Long userId, Long tenantId, String traceId, String taskId) {
        Map<String, Object> request = new HashMap<>(params != null ? params : Map.of());
        request.put("modelId", modelId);
        request.put("userId", userId);
        request.put("tenantId", tenantId);
        request.put("traceId", traceId);
        request.put("taskId", taskId);

        return buildWebClient()
                .post()
                .uri("/internal/model/image/submit")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(Map.class)
                .map(resp -> {
                    Object data = resp.get("data");
                    return data != null ? data.toString() : "";
                })
                .doOnError(e -> log.error("[ModelGatewayClient] submitImageTask failed: taskId={}", taskId, e));
    }

    /**
     * 提交视频生成任务
     */
    public Mono<String> submitVideoTask(String modelId, Map<String, Object> params,
                                         Long userId, Long tenantId, String traceId, String taskId) {
        Map<String, Object> request = new HashMap<>(params != null ? params : Map.of());
        request.put("modelId", modelId);
        request.put("userId", userId);
        request.put("tenantId", tenantId);
        request.put("traceId", traceId);
        request.put("taskId", taskId);

        return buildWebClient()
                .post()
                .uri("/internal/model/video/submit")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(Map.class)
                .map(resp -> {
                    Object data = resp.get("data");
                    return data != null ? data.toString() : "";
                });
    }

    /**
     * 生成音频（TTS，同步）
     */
    public Mono<byte[]> generateAudio(String modelId, Map<String, Object> params,
                                       Long userId, Long tenantId, String traceId, String taskId) {
        Map<String, Object> request = new HashMap<>(params != null ? params : Map.of());
        request.put("modelId", modelId);
        request.put("userId", userId);
        request.put("tenantId", tenantId);
        request.put("traceId", traceId);
        request.put("taskId", taskId);

        return buildWebClient()
                .post()
                .uri("/internal/model/audio/tts")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(byte[].class);
    }

    /**
     * 查询第三方任务状态
     */
    public Mono<TaskStatusDto> queryTaskStatus(String provider, String thirdPartyTaskId) {
        return buildWebClient()
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path("/internal/model/task/status")
                        .queryParam("provider", provider)
                        .queryParam("thirdPartyTaskId", thirdPartyTaskId)
                        .build())
                .retrieve()
                .bodyToMono(Map.class)
                .map(resp -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = (Map<String, Object>) resp.get("data");
                    if (data == null) return new TaskStatusDto("PROCESSING", 50, null, null, null);
                    return new TaskStatusDto(
                            (String) data.get("status"),
                            data.get("progress") != null ? ((Number) data.get("progress")).intValue() : 0,
                            data.get("resultUrls") != null ? (java.util.List<String>) data.get("resultUrls") : null,
                            (String) data.get("rawError"),
                            (String) data.get("friendlyError")
                    );
                })
                .onErrorReturn(new TaskStatusDto("PROCESSING", 50, null, null, null));
    }

    /**
     * 上传音频文件到文件存储服务（简化：直接返回占位 URL）
     *
     * <p>实际应调用 aigc-file 服务的上传接口。
     */
    public Mono<String> uploadAudioFile(byte[] audioBytes, String taskId, String format) {
        // TODO: 调用 aigc-file 服务上传
        // 此处返回占位 URL，实际实现在 U6(aigc-file) 完成后对接
        return Mono.just("https://tos.example.com/audio/" + taskId + "." + format);
    }

    private WebClient buildWebClient() {
        return webClientBuilder
                .baseUrl("lb://" + modelServiceName)
                .build();
    }
}
