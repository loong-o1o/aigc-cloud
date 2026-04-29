package com.aigc.business.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

/**
 * aigc-billing 服务客户端（配额校验）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BillingClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${aigc.services.billing:aigc-billing}")
    private String billingService;

    /**
     * 调用前配额校验
     *
     * @return true=允许，false=配额不足
     */
    public Mono<Boolean> checkQuota(Long userId, Long tenantId, String modelType, int estimatedTokens) {
        return buildClient()
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path("/internal/billing/quota/check")
                        .queryParam("userId", userId)
                        .queryParam("tenantId", tenantId)
                        .queryParam("modelType", modelType)
                        .queryParam("estimatedTokens", estimatedTokens)
                        .build())
                .retrieve()
                .bodyToMono(Map.class)
                .map(resp -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> data = (Map<String, Object>) resp.get("data");
                    return data != null && Boolean.TRUE.equals(data.get("allowed"));
                })
                .onErrorReturn(true); // 计费服务异常时放行，避免影响正常使用
    }

    private WebClient buildClient() {
        return webClientBuilder.baseUrl("lb://" + billingService).build();
    }
}
