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
 * 阿里云适配器
 *
 * <p>支持：
 * <ul>
 *   <li>通义万相图像生成（wanx2.1-t2i-turbo、wanx2.1-t2i-plus）</li>
 * </ul>
 *
 * <p>API 文档：https://help.aliyun.com/zh/model-studio/developer-reference/tongyi-wanxiang
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AliyunAdapter implements ModelAdapter {

    public static final String PROVIDER = "aliyun";

    private static final String BASE_URL = "https://dashscope.aliyuncs.com/api/v1";

    private final WebClient.Builder webClientBuilder;
    private final ModelErrorTranslator errorTranslator;

    @Override
    public String getProvider() {
        return PROVIDER;
    }

    @Override
    public Set<ModelType> supportedTypes() {
        return Set.of(ModelType.IMAGE);
    }

    @Override
    public Object convertRequest(UnifiedTextRequest request, ModelConfig config) {
        // 阿里云主要用于图像，文本生成暂不支持
        throw new UnsupportedOperationException("AliyunAdapter does not support text generation");
    }

    @Override
    public Object convertImageRequest(UnifiedImageRequest request, ModelConfig config) {
        // 通义万相 API 格式
        Map<String, Object> input = new LinkedHashMap<>();
        input.put("prompt", request.getPrompt());
        if (request.getNegativePrompt() != null) {
            input.put("negative_prompt", request.getNegativePrompt());
        }
        if (request.getReferenceImageUrl() != null) {
            input.put("ref_img", request.getReferenceImageUrl());
        }

        Map<String, Object> parameters = new LinkedHashMap<>();
        parameters.put("size", request.getWidth() + "*" + request.getHeight());
        parameters.put("n", request.getN());
        if (request.getStyle() != null) {
            parameters.put("style", request.getStyle());
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", config.getModelVersion());
        body.put("input", input);
        body.put("parameters", parameters);
        return body;
    }

    @Override
    public Object convertVideoRequest(UnifiedVideoRequest request, ModelConfig config) {
        throw new UnsupportedOperationException("AliyunAdapter does not support video generation");
    }

    @Override
    public Object convertAudioRequest(UnifiedAudioRequest request, ModelConfig config) {
        throw new UnsupportedOperationException("AliyunAdapter does not support audio generation");
    }

    @Override
    public Flux<String> callTextStream(Object vendorRequest, ModelConfig config) {
        throw new UnsupportedOperationException("AliyunAdapter does not support text stream");
    }

    @Override
    public Mono<Object> callText(Object vendorRequest, ModelConfig config) {
        throw new UnsupportedOperationException("AliyunAdapter does not support text generation");
    }

    @Override
    public Mono<String> submitImageTask(Object vendorRequest, ModelConfig config) {
        String apiKey = decryptApiKey(config.getApiKey());

        return buildWebClient(config)
                .post()
                .uri("/services/aigc/text2image/image-synthesis")
                // 通义万相异步任务需要 X-DashScope-Async: enable
                .header("X-DashScope-Async", "enable")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(vendorRequest)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    // 通义万相返回 output.task_id
                    @SuppressWarnings("unchecked")
                    Map<String, Object> output = (Map<String, Object>) response.get("output");
                    return output != null ? output.getOrDefault("task_id", "").toString() : "";
                })
                .onErrorMap(WebClientResponseException.class, e ->
                        errorTranslator.translateToModelException(PROVIDER, e)
                );
    }

    @Override
    public Mono<String> submitVideoTask(Object vendorRequest, ModelConfig config) {
        throw new UnsupportedOperationException("AliyunAdapter does not support video generation");
    }

    @Override
    public Mono<byte[]> callAudio(Object vendorRequest, ModelConfig config) {
        throw new UnsupportedOperationException("AliyunAdapter does not support audio generation");
    }

    @Override
    @SuppressWarnings("unchecked")
    public Mono<ThirdPartyTaskStatus> queryTaskStatus(String thirdPartyTaskId) {
        // 通义万相任务状态查询
        // 注意：实际需要 API Key，此处简化处理
        log.debug("[AliyunAdapter] Querying task status: {}", thirdPartyTaskId);

        return Mono.just(ThirdPartyTaskStatus.builder()
                .thirdPartyTaskId(thirdPartyTaskId)
                .status("PROCESSING")
                .progress(50)
                .build());
    }

    @Override
    public UnifiedResponse convertTextResponse(Object vendorResponse) {
        throw new UnsupportedOperationException("AliyunAdapter does not support text response conversion");
    }

    private WebClient buildWebClient(ModelConfig config) {
        String baseUrl = config.getApiEndpoint() != null ? config.getApiEndpoint() : BASE_URL;
        return webClientBuilder.baseUrl(baseUrl).build();
    }

    private String decryptApiKey(String encryptedApiKey) {
        try {
            String encryptionKey = System.getenv().getOrDefault("API_KEY_ENCRYPTION_KEY",
                    "default-encryption-key-32-chars!!");
            return CryptoUtils.aesDecrypt(encryptedApiKey, encryptionKey);
        } catch (Exception e) {
            log.error("[AliyunAdapter] Failed to decrypt API key", e);
            return encryptedApiKey;
        }
    }
}
