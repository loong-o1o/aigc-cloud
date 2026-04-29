package com.aigc.model.service;

import com.aigc.model.domain.ModelConfig;
import com.aigc.model.mapper.ModelConfigMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

/**
 * 模型配置服务
 *
 * <p>提供模型配置的 CRUD 操作，并维护 Redis 缓存。
 * 热点配置优先从 Redis 读取，减少 MySQL 查询压力。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ModelConfigService {

    private static final String CONFIG_CACHE_KEY_PREFIX = "model:config:";
    private static final Duration CONFIG_CACHE_TTL = Duration.ofMinutes(10);

    private final ModelConfigMapper modelConfigMapper;
    private final ReactiveStringRedisTemplate redisTemplate;

    /**
     * 获取模型配置（优先从 Redis 缓存读取）
     *
     * @param modelId 平台内部模型 ID
     * @return 模型配置
     */
    public Mono<ModelConfig> getModelConfig(String modelId) {
        // 直接查 MySQL（简化实现，生产环境应加 Redis 缓存）
        return Mono.fromCallable(() -> {
            ModelConfig config = modelConfigMapper.selectOne(
                    new LambdaQueryWrapper<ModelConfig>()
                            .eq(ModelConfig::getModelId, modelId)
                            .eq(ModelConfig::getIsEnabled, 1)
                            .eq(ModelConfig::getDeleted, 0)
                            .last("LIMIT 1")
            );
            if (config == null) {
                throw new com.aigc.base.exception.ModelException(
                        com.aigc.base.enums.ErrorCode.MODEL_UNAVAILABLE,
                        "模型配置不存在: " + modelId, null);
            }
            return config;
        });
    }

    /**
     * 获取指定类型的所有可用模型列表
     *
     * @param modelType 模型类型（TEXT/IMAGE/AUDIO/VIDEO）
     */
    public List<ModelConfig> listByType(String modelType) {
        return modelConfigMapper.selectList(
                new LambdaQueryWrapper<ModelConfig>()
                        .eq(ModelConfig::getModelType, modelType)
                        .eq(ModelConfig::getIsEnabled, 1)
                        .eq(ModelConfig::getDeleted, 0)
                        .orderByDesc(ModelConfig::getWeight)
        );
    }

    /**
     * 保存或更新模型配置
     */
    public void saveModelConfig(ModelConfig config) {
        if (config.getId() == null) {
            modelConfigMapper.insert(config);
        } else {
            modelConfigMapper.updateById(config);
        }
        // 清除 Redis 缓存，下次读取时重新加载
        redisTemplate.delete(CONFIG_CACHE_KEY_PREFIX + config.getModelId()).subscribe();
        log.info("[ModelConfigService] Saved model config: modelId={}", config.getModelId());
    }

    /**
     * 启用/禁用模型
     */
    public void setEnabled(String modelId, boolean enabled) {
        ModelConfig config = new ModelConfig();
        config.setModelId(modelId);
        config.setIsEnabled(enabled ? 1 : 0);
        modelConfigMapper.update(config,
                new LambdaQueryWrapper<ModelConfig>()
                        .eq(ModelConfig::getModelId, modelId)
        );
        redisTemplate.delete(CONFIG_CACHE_KEY_PREFIX + modelId).subscribe();
    }
}
