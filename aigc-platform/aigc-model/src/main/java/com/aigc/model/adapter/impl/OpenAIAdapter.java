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
 * OpenAI 兼容接口适配器
 *
 * <p>支持所有兼容 OpenAI Chat Completions API 的模型，包括：
 * <ul>
 *   <li>OpenAI GPT 系列</li>
 *   <li>兼容 OpenAI 格式的第三方模型</li>
 *   <li>通过代理访问的模型</li>
 * </ul>
 *
 * <p>API 地址可通过 model_config.api_endpoint 自定义配置。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OpenAIAdapter implements ModelAdapter {

    public static final String PROVIDER = "openai";

    private static final String DEFAULT_BASE_URL = "https://api.openai.com/v1";

    private final WebClient.Builder webClientBuilder;
    private final ModelErrorTranslator errorTranslator;

    @Override
    public String getProvider() {
        return PROVIDER;
    }

    @Override
    public Set<ModelType> supportedTypes() {
        return Set.of(ModelType.TEXT);
    }

    @Override
    public Object convertRequest(UnifiedTextRequest request, ModelConfig config) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", config.getModelVersion());
        body.put("stream", request.getStream());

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
        body.put("n", request.getN());
        body.put("size", request.getWidth() + "x" + request.getHeight());
        body.put("response_format", "url");
        return body;
    }

    @Override
    public Object convertVideoRequest(UnifiedVideoRequest request, ModelConfig config) {
        throw new UnsupportedOperationException("OpenAIAdapter does not support video generation");
    }

    @Override
    public Object convertAudioRequest(UnifiedAudioRequest request, ModelConfig config) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", config.getModelVersion());
        body.put("input", request.getText());
        body.put("voice", request.getVoiceId() != null ? request.getVoiceId() : "alloy");
        body.put("response_format", request.getFormat());
        body.put("speed", request.getSpeed());
        return body;
    }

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
                .map(line -> line.substring(6))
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
        // OpenAI DALL-E 是同步接口，直接返回图像 URL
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
                    // OpenAI 直接返回图像 URL，包装为伪任务 ID
                    @SuppressWarnings("unchecked")
                    List<Map<String, Object>> data = (List<Map<String, Object>>) response.get("data");
                    if (data != null && !data.isEmpty()) {
                        Map<String, Object> item = data.get(0);
                        return "openai_sync_" + item.getOrDefault("url", "");
                    }
                    return "";
                })
                .onErrorMap(WebClientResponseException.class, e ->
                        errorTranslator.translateToModelException(PROVIDER, e)
                );
    }

    @Override
    public Mono<String> submitVideoTask(Object vendorRequest, ModelConfig config) {
        throw new UnsupportedOperationException("OpenAIAdapter does not support video generation");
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
        // OpenAI 图像生成是同步的，无需查询状态
        return Mono.just(ThirdPartyTaskStatus.builder()
                .thirdPartyTaskId(thirdPartyTaskId)
                .status("SUCCESS")
                .progress(100)
                .build());
    }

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

    private WebClient buildWebClient(ModelConfig config) {
        String baseUrl = config.getApiEndpoint() != null ? config.getApiEndpoint() : DEFAULT_BASE_URL;
        return webClientBuilder.baseUrl(baseUrl).build();
    }

    private String decryptApiKey(String encryptedApiKey) {
        try {
            String encryptionKey = System.getenv().getOrDefault("API_KEY_ENCRYPTION_KEY",
                    "default-encryption-key-32-chars!!");
            return CryptoUtils.aesDecrypt(encryptedApiKey, encryptionKey);
        } catch (Exception e) {
            log.error("[OpenAIAdapter] Failed to decrypt API key", e);
            return encryptedApiKey;
        }
    }
}
