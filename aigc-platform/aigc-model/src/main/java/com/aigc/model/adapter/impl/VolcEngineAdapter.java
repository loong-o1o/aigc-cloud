package com.aigc.model.adapter.impl;

import com.aigc.base.enums.ModelType;
import com.aigc.model.adapter.ModelAdapter;
import com.aigc.model.domain.ModelConfig;
import com.aigc.model.dto.*;
import com.aigc.model.error.ModelErrorTranslator;
import com.aigc.tools.crypto.CryptoUtils;
import com.aigc.tools.json.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.*;

/**
 * 火山引擎适配器
 *
 * <p>支持：
 * <ul>
 *   <li>豆包文本生成（doubao-pro-32k、doubao-lite-32k 等）</li>
 *   <li>豆包图像生成（doubao-seedream-3-0）</li>
 *   <li>豆包视频生成（doubao-seedance-1-0）</li>
 *   <li>豆包 TTS（doubao-tts）</li>
 * </ul>
 *
 * <p>API 文档：https://www.volcengine.com/docs/82379/1099475
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VolcEngineAdapter implements ModelAdapter {

    public static final String PROVIDER = "volcengine";

    /** 火山引擎 ARK API 基础地址 */
    private static final String BASE_URL = "https://ark.volcengine.com/api/v3";

    private final WebClient.Builder webClientBuilder;
    private final ModelErrorTranslator errorTranslator;

    @Override
    public String getProvider() {
        return PROVIDER;
    }

    @Override
    public Set<ModelType> supportedTypes() {
        return Set.of(ModelType.TEXT, ModelType.IMAGE, ModelType.VIDEO, ModelType.AUDIO);
    }

    // ==================== 请求转换 ====================

    @Override
    public Object convertRequest(UnifiedTextRequest request, ModelConfig config) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", config.getModelVersion());
        body.put("stream", request.getStream());

        // 构建 messages
        List<Map<String, String>> messages = new ArrayList<>();
        if (request.getSystemPrompt() != null) {
            messages.add(Map.of("role", "system", "content", request.getSystemPrompt()));
        }
        if (request.getMessages() != null && !request.getMessages().isEmpty()) {
            request.getMessages().forEach(m ->
                    messages.add(Map.of("role", m.getRole(), "content", m.getContent()))
            );
        } else if (request.getPrompt() != null) {
            messages.add(Map.of("role", "user", "content", request.getPrompt()));
        }
        body.put("messages", messages);

        if (request.getTemperature() != null) body.put("temperature", request.getTemperature());
        if (request.getMaxTokens() != null) body.put("max_tokens", request.getMaxTokens());
        if (request.getTopP() != null) body.put("top_p", request.getTopP());

        return body;
    }

    @Override
    public Object convertImageRequest(UnifiedImageRequest request, ModelConfig config) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", config.getModelVersion());
        body.put("prompt", request.getPrompt());
        if (request.getNegativePrompt() != null) body.put("negative_prompt", request.getNegativePrompt());

        Map<String, Object> size = Map.of(
                "width", request.getWidth(),
                "height", request.getHeight()
        );
        body.put("size", request.getWidth() + "x" + request.getHeight());
        body.put("n", request.getN());
        return body;
    }

    @Override
    public Object convertVideoRequest(UnifiedVideoRequest request, ModelConfig config) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", config.getModelVersion());
        body.put("content", List.of(
                Map.of("type", "text", "text", request.getPrompt())
        ));
        body.put("duration", request.getDurationSeconds());
        body.put("resolution", request.getResolution());
        return body;
    }

    @Override
    public Object convertAudioRequest(UnifiedAudioRequest request, ModelConfig config) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", config.getModelVersion());
        body.put("text", request.getText());
        body.put("voice_type", request.getVoiceId());
        body.put("speed_ratio", request.getSpeed());
        body.put("volume_ratio", request.getVolume());
        body.put("pitch_ratio", request.getPitch().doubleValue());
        body.put("encoding", request.getFormat().toUpperCase());
        return body;
    }

    // ==================== API 调用 ====================

    @Override
    public Flux<String> callTextStream(Object vendorRequest, ModelConfig config) {
        String apiKey = decryptApiKey(config.getApiKey());

        return buildWebClient(config)
                .post()
                .uri("/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(vendorRequest)
                .retrieve()
                .bodyToFlux(String.class)
                .filter(line -> line.startsWith("data: ") && !line.equals("data: [DONE]"))
                .map(line -> line.substring(6)) // 去掉 "data: " 前缀
                .mapNotNull(json -> {
                    try {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> chunk = (Map<String, Object>) JsonUtils.fromJson(json, Map.class);
                        List<?> choices = (List<?>) chunk.get("choices");
                        if (choices != null && !choices.isEmpty()) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> choice = (Map<String, Object>) choices.get(0);
                            @SuppressWarnings("unchecked")
                            Map<String, Object> delta = (Map<String, Object>) choice.get("delta");
                            if (delta != null) {
                                return (String) delta.get("content");
                            }
                        }
                        return null;
                    } catch (Exception e) {
                        log.debug("[VolcEngineAdapter] Failed to parse stream chunk: {}", json);
                        return null;
                    }
                })
                .onErrorMap(WebClientResponseException.class, e ->
                        errorTranslator.translateToModelException(PROVIDER, e)
                );
    }

    @Override
    public Mono<Object> callText(Object vendorRequest, ModelConfig config) {
        String apiKey = decryptApiKey(config.getApiKey());

        return buildWebClient(config)
                .post()
                .uri("/chat/completions")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(vendorRequest)
                .retrieve()
                .bodyToMono(Map.class)
                .cast(Object.class)
                .onErrorMap(WebClientResponseException.class, e ->
                        errorTranslator.translateToModelException(PROVIDER, e)
                );
    }

    @Override
    public Mono<String> submitImageTask(Object vendorRequest, ModelConfig config) {
        String apiKey = decryptApiKey(config.getApiKey());

        return buildWebClient(config)
                .post()
                .uri("/images/generations")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(vendorRequest)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    // 火山引擎图像生成返回任务ID
                    Object taskId = response.get("task_id");
                    return taskId != null ? taskId.toString() : "";
                })
                .onErrorMap(WebClientResponseException.class, e ->
                        errorTranslator.translateToModelException(PROVIDER, e)
                );
    }

    @Override
    public Mono<String> submitVideoTask(Object vendorRequest, ModelConfig config) {
        String apiKey = decryptApiKey(config.getApiKey());

        return buildWebClient(config)
                .post()
                .uri("/videos/generations")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(vendorRequest)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    Object taskId = response.get("task_id");
                    return taskId != null ? taskId.toString() : "";
                })
                .onErrorMap(WebClientResponseException.class, e ->
                        errorTranslator.translateToModelException(PROVIDER, e)
                );
    }

    @Override
    public Mono<byte[]> callAudio(Object vendorRequest, ModelConfig config) {
        String apiKey = decryptApiKey(config.getApiKey());

        return buildWebClient(config)
                .post()
                .uri("/audio/speech")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(vendorRequest)
                .retrieve()
                .bodyToMono(byte[].class)
                .onErrorMap(WebClientResponseException.class, e ->
                        errorTranslator.translateToModelException(PROVIDER, e)
                );
    }

    @Override
    public Mono<ThirdPartyTaskStatus> queryTaskStatus(String thirdPartyTaskId) {
        // 火山引擎任务状态查询需要 API Key，此处通过 taskId 前缀判断使用哪个配置
        // 实际实现中需要从 Redis 或 DB 查询对应的 API Key
        // 简化实现：返回 PROCESSING 状态，实际应查询火山引擎 API
        log.warn("[VolcEngineAdapter] queryTaskStatus not fully implemented, taskId={}", thirdPartyTaskId);
        return Mono.just(ThirdPartyTaskStatus.builder()
                .thirdPartyTaskId(thirdPartyTaskId)
                .status("PROCESSING")
                .progress(50)
                .build());
    }

    // ==================== 响应转换 ====================

    @Override
    @SuppressWarnings("unchecked")
    public UnifiedResponse convertTextResponse(Object vendorResponse) {
        Map<String, Object> response = (Map<String, Object>) vendorResponse;
        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");

        String content = "";
        String finishReason = "stop";
        if (choices != null && !choices.isEmpty()) {
            Map<String, Object> choice = choices.get(0);
            Map<String, Object> message = (Map<String, Object>) choice.get("message");
            if (message != null) {
                content = (String) message.getOrDefault("content", "");
            }
            finishReason = (String) choice.getOrDefault("finish_reason", "stop");
        }

        Map<String, Object> usage = (Map<String, Object>) response.getOrDefault("usage", Map.of());
        Integer inputTokens = (Integer) usage.getOrDefault("prompt_tokens", 0);
        Integer outputTokens = (Integer) usage.getOrDefault("completion_tokens", 0);

        return UnifiedResponse.builder()
                .content(content)
                .inputTokens(inputTokens)
                .outputTokens(outputTokens)
                .finishReason(finishReason)
                .build();
    }

    // ==================== 私有方法 ====================

    private WebClient buildWebClient(ModelConfig config) {
        String baseUrl = config.getApiEndpoint() != null ? config.getApiEndpoint() : BASE_URL;
        return webClientBuilder.baseUrl(baseUrl).build();
    }

    private String decryptApiKey(String encryptedApiKey) {
        try {
            // API Key 使用 AES-GCM 加密存储，运行时解密
            // 加密密钥从环境变量获取
            String encryptionKey = System.getenv().getOrDefault("API_KEY_ENCRYPTION_KEY",
                    "default-encryption-key-32-chars!!");
            return CryptoUtils.aesDecrypt(encryptedApiKey, encryptionKey);
        } catch (Exception e) {
            log.error("[VolcEngineAdapter] Failed to decrypt API key", e);
            // 解密失败时尝试直接使用（兼容未加密的配置）
            return encryptedApiKey;
        }
    }
}
