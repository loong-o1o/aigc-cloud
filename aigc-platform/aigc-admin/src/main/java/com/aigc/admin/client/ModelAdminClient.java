package com.aigc.admin.client;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

/**
 * aigc-model 管理客户端（同步 RestTemplate，管理操作无需响应式）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ModelAdminClient {

    private final RestTemplate restTemplate;

    @Value("${aigc.services.model-url:http://aigc-model}")
    private String modelServiceUrl;

    /** 触发熔断 */
    public void triggerCircuitBreaker(String modelId) {
        restTemplate.postForEntity(
                modelServiceUrl + "/internal/model/circuit-breaker/trigger?modelId=" + modelId,
                null, Map.class);
    }

    /** 恢复熔断 */
    public void recoverCircuitBreaker(String modelId) {
        restTemplate.postForEntity(
                modelServiceUrl + "/internal/model/circuit-breaker/recover?modelId=" + modelId,
                null, Map.class);
    }

    /** 获取模型列表 */
    public Map getModelList(String modelType) {
        return restTemplate.getForObject(
                modelServiceUrl + "/internal/model/config/list?modelType=" + modelType,
                Map.class);
    }
}
