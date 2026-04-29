package com.aigc.model.adapter.impl;

import com.aigc.base.enums.ModelType;
import com.aigc.model.adapter.ModelAdapter;
import com.aigc.model.domain.ModelConfig;
import com.aigc.model.dto.*;
import com.aigc.model.error.ModelErrorTranslator;
import com.aigc.tools.json.JsonUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.*;

/**
 * 自托管模型适配器
 *
 * <p>支持通过 Ollama、vLLM 等框架部署的本地/私有模型。
 * 这些框架通常提供 OpenAI 兼容的 API，因此复用 OpenAI 格式。
 *
 * <p>API 地址从 model_config.api_endpoint 读取（如 http://localhost:11434/v1）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PrivateModelAdapter implements ModelAdapter {

    public static final String PROVIDER = "private";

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
        // 私有模型通常兼容 OpenAI 格式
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

        return body;
    }

    @Override
    public Object convertImageRequest(UnifiedImageRequest request, ModelConfig config) {
        throw new UnsupportedOperationException("PrivateModelAdapter does not support image generation");
    }

    @Override
    public Object convertVideoRequest(UnifiedVideoRequest request, ModelConfig config) {
        throw new UnsupportedOperationException("PrivateModelAdapter does not support video generation");
    }

    @Override
    public Object convertAudioRequest(UnifiedAudioRequest request, ModelConfig config) {
        throw new UnsupportedOperationException("PrivateModelAdapter does not support audio generation");
    }

    @Override
    public Flux<String> callTextStream(Object vendorRequest, ModelConfig config) {
        if (config.getApiEndpoint() == null) {
            return Flux.error(new IllegalStateException("Private model API endpoint is not configured"));
        }

        return buildWebClient(config)
                .post()
                .uri("/chat/completions")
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
        return buildWebClient(config)
                .post()
                .uri("/chat/completions")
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
        throw new UnsupportedOperationException("PrivateModelAdapter does not support image generation");
    }

    @Override
    public Mono<String> submitVideoTask(Object vendorRequest, ModelConfig config) {
        throw new UnsupportedOperationException("PrivateModelAdapter does not support video generation");
    }

    @Override
    public Mono<byte[]> callAudio(Object vendorRequest, ModelConfig config) {
        throw new UnsupportedOperationException("PrivateModelAdapter does not support audio generation");
    }

    @Override
    public Mono<ThirdPartyTaskStatus> queryTaskStatus(String thirdPartyTaskId) {
        throw new UnsupportedOperationException("PrivateModelAdapter does not support async task query");
    }

    @Override
    @SuppressWarnings("unchecked")
    public UnifiedResponse convertTextResponse(Object vendorResponse) {
        Map<String, Object> response = (Map<String, Object>) vendorResponse;
        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");

        String content = "";
        if (choices != null && !choices.isEmpty()) {
            Map<String, Object> choice = choices.get(0);
            Map<String, Object> message = (Map<String, Object>) choice.get("message");
            if (message != null) {
                content = (String) message.getOrDefault("content", "");
            }
        }

        return UnifiedResponse.builder()
                .content(content)
                .inputTokens(0)
                .outputTokens(0)
                .finishReason("stop")
                .build();
    }

    private WebClient buildWebClient(ModelConfig config) {
        return webClientBuilder.baseUrl(config.getApiEndpoint()).build();
    }
}
