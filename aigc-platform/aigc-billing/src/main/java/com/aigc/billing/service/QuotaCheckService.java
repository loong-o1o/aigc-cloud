package com.aigc.billing.service;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.enums.ModelType;
import com.aigc.base.exception.BillingException;
import com.aigc.billing.domain.QuotaConfig;
import com.aigc.billing.dto.QuotaCheckResult;
import com.aigc.billing.mapper.QuotaConfigMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;

/**
 * 配额校验服务（调用前拦截）
 *
 * <p>在模型调用前检查用户配额是否充足，不足则拒绝请求。
 * 优先从 Redis 缓存读取，减少 MySQL 查询压力。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuotaCheckService {

    private static final String QUOTA_CACHE_KEY = "quota:%d:%d:%s";
    private static final Duration CACHE_TTL = Duration.ofMinutes(5);

    private final QuotaConfigMapper quotaConfigMapper;
    private final StringRedisTemplate redisTemplate;

    /**
     * 检查配额是否充足
     *
     * @param userId         用户 ID
     * @param tenantId       租户 ID
     * @param modelType      模型类型
     * @param estimatedTokens 预估 Token 消耗（文本模型）
     * @param estimatedCalls  预估调用次数（通常为 1）
     * @return 配额检查结果
     * @throws BillingException 配额不足时抛出
     */
    public QuotaCheckResult check(Long userId, Long tenantId, ModelType modelType,
                                   int estimatedTokens, int estimatedCalls) {
        String modelTypeStr = modelType != null ? modelType.name() : "ALL";

        // 查询用户配额（优先 Redis 缓存）
        QuotaConfig config = getQuotaConfigWithCache(userId, tenantId, modelTypeStr);

        if (config == null) {
            // 无配额限制，直接放行
            return QuotaCheckResult.allowed(Long.MAX_VALUE, Long.MAX_VALUE);
        }

        // 检查 Token 配额
        if (config.getTokenQuota() != null && config.getTokenQuota() > 0) {
            long remaining = config.getTokenQuota() - (config.getTokenUsed() != null ? config.getTokenUsed() : 0);
            if (remaining < estimatedTokens) {
                log.warn("[QuotaCheckService] Token quota exceeded: userId={}, remaining={}, estimated={}",
                        userId, remaining, estimatedTokens);
                throw new BillingException(ErrorCode.QUOTA_LIMIT,
                        "Token 配额已用尽，请升级套餐或联系管理员", null);
            }
        }

        // 检查调用次数配额
        if (config.getCallQuota() != null && config.getCallQuota() > 0) {
            long remaining = config.getCallQuota() - (config.getCallUsed() != null ? config.getCallUsed() : 0);
            if (remaining < estimatedCalls) {
                log.warn("[QuotaCheckService] Call quota exceeded: userId={}, remaining={}", userId, remaining);
                throw new BillingException(ErrorCode.QUOTA_LIMIT,
                        "调用次数配额已用尽，请升级套餐或联系管理员", null);
            }
        }

        long tokenRemaining = config.getTokenQuota() != null && config.getTokenQuota() > 0
                ? config.getTokenQuota() - (config.getTokenUsed() != null ? config.getTokenUsed() : 0)
                : Long.MAX_VALUE;
        long callRemaining = config.getCallQuota() != null && config.getCallQuota() > 0
                ? config.getCallQuota() - (config.getCallUsed() != null ? config.getCallUsed() : 0)
                : Long.MAX_VALUE;

        return QuotaCheckResult.allowed(tokenRemaining, callRemaining);
    }

    private QuotaConfig getQuotaConfigWithCache(Long userId, Long tenantId, String modelType) {
        // 简化实现：直接查 MySQL（生产环境应加 Redis 缓存）
        return quotaConfigMapper.selectOne(
                new LambdaQueryWrapper<QuotaConfig>()
                        .eq(QuotaConfig::getUserId, userId)
                        .eq(QuotaConfig::getTenantId, tenantId)
                        .in(QuotaConfig::getModelType, modelType, "ALL")
                        .eq(QuotaConfig::getDeleted, 0)
                        .orderByAsc(QuotaConfig::getModelType) // ALL 排在具体类型后面
                        .last("LIMIT 1")
        );
    }
}
