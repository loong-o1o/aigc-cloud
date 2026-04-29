package com.aigc.model.service;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.exception.ModelException;
import com.aigc.model.domain.ModelConfig;
import com.aigc.model.domain.ModelInstance;
import com.aigc.model.mapper.ModelConfigMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 模型路由服务
 *
 * <p>职责：
 * <ul>
 *   <li>从 MySQL 查询可用模型实例</li>
 *   <li>从 Redis 读取实例健康状态</li>
 *   <li>过滤熔断中的实例</li>
 *   <li>按权重随机选择最优实例</li>
 *   <li>记录调用成功/失败，更新熔断状态</li>
 * </ul>
 *
 * <p>熔断状态存储在 Redis，支持多实例部署时状态共享。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelRouterService {

    /** Redis Key 前缀 */
    private static final String HEALTH_KEY_PREFIX = "model:health:";
    private static final String FAILURE_COUNT_KEY_PREFIX = "model:failure:";

    /** 熔断阈值：1分钟内失败次数超过此值则熔断 */
    private static final int CIRCUIT_BREAKER_THRESHOLD = 5;

    /** 熔断持续时间 */
    private static final Duration CIRCUIT_OPEN_DURATION = Duration.ofSeconds(60);

    /** 失败计数窗口时间 */
    private static final Duration FAILURE_COUNT_WINDOW = Duration.ofMinutes(1);

    /** 健康状态值 */
    public static final String STATUS_HEALTHY = "HEALTHY";
    public static final String STATUS_DEGRADED = "DEGRADED";
    public static final String STATUS_CIRCUIT_OPEN = "CIRCUIT_OPEN";

    private final ModelConfigMapper modelConfigMapper;
    private final ReactiveStringRedisTemplate redisTemplate;

    /**
     * 选择最优模型实例
     *
     * @param modelId 平台内部模型 ID
     * @return 选中的模型实例
     */
    public Mono<ModelInstance> selectInstance(String modelId) {
        // 1. 查询 MySQL 获取该 modelId 的所有启用实例
        List<ModelConfig> configs = modelConfigMapper.selectList(
                new LambdaQueryWrapper<ModelConfig>()
                        .eq(ModelConfig::getModelId, modelId)
                        .eq(ModelConfig::getIsEnabled, 1)
                        .eq(ModelConfig::getDeleted, 0)
        );

        if (configs.isEmpty()) {
            log.error("[ModelRouter] No enabled config found for modelId: {}", modelId);
            return Mono.error(new ModelException(ErrorCode.MODEL_UNAVAILABLE,
                    "模型服务暂不可用，请稍后重试", "No enabled config for: " + modelId));
        }

        // 2. 批量查询 Redis 健康状态，过滤熔断实例
        List<String> instanceIds = configs.stream()
                .map(c -> c.getModelId())
                .toList();

        List<String> healthKeys = instanceIds.stream()
                .map(id -> HEALTH_KEY_PREFIX + id)
                .toList();

        return redisTemplate.opsForValue()
                .multiGet(healthKeys)
                .flatMap(statuses -> {
                    // 3. 过滤可用实例（HEALTHY 或 DEGRADED，排除 CIRCUIT_OPEN）
                    List<ModelConfig> availableConfigs = new java.util.ArrayList<>();
                    for (int i = 0; i < configs.size(); i++) {
                        String status = (statuses != null && i < statuses.size()) ? statuses.get(i) : null;
                        if (!STATUS_CIRCUIT_OPEN.equals(status)) {
                            availableConfigs.add(configs.get(i));
                        }
                    }

                    if (availableConfigs.isEmpty()) {
                        log.error("[ModelRouter] All instances circuit open for modelId: {}", modelId);
                        return Mono.error(new ModelException(ErrorCode.MODEL_UNAVAILABLE,
                                "模型服务暂不可用，请稍后重试", "All instances circuit open for: " + modelId));
                    }

                    // 4. 按权重随机选择
                    ModelConfig selected = weightedRandom(availableConfigs);
                    log.debug("[ModelRouter] Selected instance: modelId={}, provider={}",
                            selected.getModelId(), selected.getProvider());

                    return Mono.just(ModelInstance.builder()
                            .instanceId(selected.getModelId())
                            .modelId(selected.getModelId())
                            .provider(selected.getProvider())
                            .weight(selected.getWeight())
                            .fallbackModelId(selected.getFallbackModelId())
                            .healthStatus(STATUS_HEALTHY)
                            .build());
                })
                .onErrorResume(ModelException.class, Mono::error)
                .onErrorResume(e -> {
                    // Redis 异常时降级：直接选第一个实例
                    log.warn("[ModelRouter] Redis error, using first available instance: {}", e.getMessage());
                    ModelConfig first = configs.get(0);
                    return Mono.just(ModelInstance.builder()
                            .instanceId(first.getModelId())
                            .modelId(first.getModelId())
                            .provider(first.getProvider())
                            .weight(first.getWeight())
                            .fallbackModelId(first.getFallbackModelId())
                            .healthStatus(STATUS_HEALTHY)
                            .build());
                });
    }

    /**
     * 记录调用成功，重置失败计数
     */
    public void recordSuccess(String instanceId) {
        redisTemplate.opsForValue()
                .set(HEALTH_KEY_PREFIX + instanceId, STATUS_HEALTHY)
                .subscribe();
        redisTemplate.delete(FAILURE_COUNT_KEY_PREFIX + instanceId)
                .subscribe();
    }

    /**
     * 记录调用失败，更新熔断状态
     */
    public void recordFailure(String instanceId) {
        String failureKey = FAILURE_COUNT_KEY_PREFIX + instanceId;

        redisTemplate.opsForValue()
                .increment(failureKey)
                .flatMap(count -> {
                    // 首次失败时设置过期时间
                    if (count == 1) {
                        return redisTemplate.expire(failureKey, FAILURE_COUNT_WINDOW)
                                .thenReturn(count);
                    }
                    return Mono.just(count);
                })
                .flatMap(count -> {
                    if (count >= CIRCUIT_BREAKER_THRESHOLD) {
                        log.warn("[ModelRouter] Circuit breaker triggered for instanceId: {}, failures: {}",
                                instanceId, count);
                        return redisTemplate.opsForValue()
                                .set(HEALTH_KEY_PREFIX + instanceId, STATUS_CIRCUIT_OPEN,
                                        CIRCUIT_OPEN_DURATION);
                    }
                    return Mono.empty();
                })
                .subscribe();
    }

    /**
     * 手动触发熔断（由 admin 服务调用）
     */
    public Mono<Void> triggerCircuitBreaker(String instanceId) {
        log.info("[ModelRouter] Manually triggering circuit breaker for: {}", instanceId);
        return redisTemplate.opsForValue()
                .set(HEALTH_KEY_PREFIX + instanceId, STATUS_CIRCUIT_OPEN, CIRCUIT_OPEN_DURATION)
                .then();
    }

    /**
     * 手动恢复熔断（由 admin 服务调用）
     */
    public Mono<Void> recoverCircuitBreaker(String instanceId) {
        log.info("[ModelRouter] Manually recovering circuit breaker for: {}", instanceId);
        return redisTemplate.opsForValue()
                .set(HEALTH_KEY_PREFIX + instanceId, STATUS_HEALTHY)
                .then(redisTemplate.delete(FAILURE_COUNT_KEY_PREFIX + instanceId))
                .then();
    }

    /**
     * 加权随机选择
     */
    private ModelConfig weightedRandom(List<ModelConfig> configs) {
        int totalWeight = configs.stream().mapToInt(ModelConfig::getWeight).sum();
        int random = ThreadLocalRandom.current().nextInt(totalWeight);
        int cumulative = 0;
        for (ModelConfig config : configs) {
            cumulative += config.getWeight();
            if (random < cumulative) {
                return config;
            }
        }
        return configs.get(configs.size() - 1);
    }
}
