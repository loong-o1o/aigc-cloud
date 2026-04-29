package com.aigc.billing.service;

import com.aigc.base.enums.ModelType;
import com.aigc.billing.domain.QuotaConfig;
import com.aigc.billing.dto.QuotaStatus;
import com.aigc.billing.mapper.QuotaConfigMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * 配额管理服务
 *
 * <p>职责：
 * <ul>
 *   <li>配额查询（Redis 缓存 + MySQL 持久化）</li>
 *   <li>配额扣减（计费事件消费后调用）</li>
 *   <li>子账户配额分配</li>
 *   <li>周期配额重置（由 aigc-scheduler 定时调用）</li>
 *   <li>配额预警检测</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuotaService {

    /** Redis Key 格式：quota:{tenantId}:{userId}:{modelType} */
    private static final String QUOTA_KEY_FORMAT = "quota:%d:%d:%s";
    private static final Duration QUOTA_CACHE_TTL = Duration.ofMinutes(5);

    private final QuotaConfigMapper quotaConfigMapper;
    private final StringRedisTemplate redisTemplate;

    /**
     * 获取配额状态
     */
    public QuotaStatus getQuotaStatus(Long userId, Long tenantId, ModelType modelType) {
        String modelTypeStr = modelType != null ? modelType.name() : "ALL";
        QuotaConfig config = getQuotaConfig(userId, tenantId, modelTypeStr);

        if (config == null) {
            // 无配额限制
            return QuotaStatus.builder()
                    .userId(userId)
                    .tenantId(tenantId)
                    .tokenQuota(-1L)
                    .tokenUsed(0L)
                    .callQuota(-1L)
                    .callUsed(0L)
                    .unlimited(true)
                    .build();
        }

        return QuotaStatus.builder()
                .userId(userId)
                .tenantId(tenantId)
                .tokenQuota(config.getTokenQuota())
                .tokenUsed(config.getTokenUsed())
                .callQuota(config.getCallQuota())
                .callUsed(config.getCallUsed())
                .unlimited(config.getTokenQuota() == -1 && config.getCallQuota() == -1)
                .warningThreshold(config.getWarningThreshold())
                .build();
    }

    /**
     * 扣减配额（计费事件消费后调用）
     */
    public void deductQuota(Long userId, Long tenantId, ModelType modelType,
                             long tokenUsage, int callCount) {
        String modelTypeStr = modelType != null ? modelType.name() : "ALL";

        // 更新 MySQL
        quotaConfigMapper.update(null,
                new LambdaUpdateWrapper<QuotaConfig>()
                        .eq(QuotaConfig::getUserId, userId)
                        .eq(QuotaConfig::getTenantId, tenantId)
                        .in(QuotaConfig::getModelType, modelTypeStr, "ALL")
                        .eq(QuotaConfig::getDeleted, 0)
                        .setSql(tokenUsage > 0, "token_used = token_used + " + tokenUsage)
                        .setSql(callCount > 0, "call_used = call_used + " + callCount)
        );

        // 清除 Redis 缓存，下次查询时重新加载
        String cacheKey = String.format(QUOTA_KEY_FORMAT, tenantId, userId, modelTypeStr);
        redisTemplate.delete(cacheKey);

        // 检查配额预警
        checkWarning(userId, tenantId, modelTypeStr);
    }

    /**
     * 分配子账户配额
     */
    public void allocateQuota(Long parentUserId, Long childUserId, Long tenantId,
                               String modelType, Long tokenQuota, Long callQuota) {
        QuotaConfig existing = quotaConfigMapper.selectOne(
                new LambdaQueryWrapper<QuotaConfig>()
                        .eq(QuotaConfig::getUserId, childUserId)
                        .eq(QuotaConfig::getTenantId, tenantId)
                        .eq(QuotaConfig::getModelType, modelType)
                        .eq(QuotaConfig::getDeleted, 0)
        );

        if (existing != null) {
            // 更新已有配额
            existing.setTokenQuota(tokenQuota);
            existing.setCallQuota(callQuota);
            quotaConfigMapper.updateById(existing);
        } else {
            // 新建配额
            QuotaConfig config = new QuotaConfig();
            config.setUserId(childUserId);
            config.setTenantId(tenantId);
            config.setQuotaType("SUB_USER");
            config.setModelType(modelType);
            config.setTokenQuota(tokenQuota);
            config.setTokenUsed(0L);
            config.setCallQuota(callQuota);
            config.setCallUsed(0L);
            config.setPeriod("MONTHLY");
            config.setWarningThreshold(80);
            config.setParentUserId(parentUserId);
            quotaConfigMapper.insert(config);
        }

        log.info("[QuotaService] Quota allocated: childUserId={}, tokenQuota={}, callQuota={}",
                childUserId, tokenQuota, callQuota);
    }

    /**
     * 重置周期配额（由 aigc-scheduler 定时调用）
     */
    public void resetPeriodQuota(Long tenantId) {
        quotaConfigMapper.update(null,
                new LambdaUpdateWrapper<QuotaConfig>()
                        .eq(QuotaConfig::getTenantId, tenantId)
                        .eq(QuotaConfig::getPeriod, "MONTHLY")
                        .eq(QuotaConfig::getDeleted, 0)
                        .set(QuotaConfig::getTokenUsed, 0L)
                        .set(QuotaConfig::getCallUsed, 0L)
        );
        log.info("[QuotaService] Period quota reset for tenantId={}", tenantId);
    }

    // ==================== 私有方法 ====================

    private QuotaConfig getQuotaConfig(Long userId, Long tenantId, String modelType) {
        return quotaConfigMapper.selectOne(
                new LambdaQueryWrapper<QuotaConfig>()
                        .eq(QuotaConfig::getUserId, userId)
                        .eq(QuotaConfig::getTenantId, tenantId)
                        .eq(QuotaConfig::getModelType, modelType)
                        .eq(QuotaConfig::getDeleted, 0)
                        .last("LIMIT 1")
        );
    }

    private void checkWarning(Long userId, Long tenantId, String modelType) {
        QuotaConfig config = getQuotaConfig(userId, tenantId, modelType);
        if (config == null || config.getWarningThreshold() == null) return;

        if (config.getTokenQuota() > 0 && config.getTokenUsed() != null) {
            double usageRate = (double) config.getTokenUsed() / config.getTokenQuota() * 100;
            if (usageRate >= config.getWarningThreshold()) {
                log.warn("[QuotaService] Quota warning: userId={}, usage={}%, threshold={}%",
                        userId, (int) usageRate, config.getWarningThreshold());
                // TODO: 发布配额预警事件（通知用户）
            }
        }
    }
}
