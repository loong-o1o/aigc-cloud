package com.aigc.base.constants;

/**
 * Redis 缓存 Key 常量
 * <p>
 * 命名规范：{业务模块}:{实体}:{标识}
 */
public final class CacheKeyConstants {

    private CacheKeyConstants() {}

    // ==================== 任务相关 ====================
    /** 任务状态 Key：task:status:{taskId} */
    public static final String TASK_STATUS_PREFIX = "task:status:";

    /** 任务SSE订阅 Key：task:sse:{taskId} */
    public static final String TASK_SSE_PREFIX = "task:sse:";

    // ==================== 配额相关 ====================
    /** 用户配额 Key：quota:{tenantId}:{userId} */
    public static final String QUOTA_PREFIX = "quota:";

    /** 配额计数 Key：quota:count:{tenantId}:{userId}:{period} */
    public static final String QUOTA_COUNT_PREFIX = "quota:count:";

    // ==================== 限流相关 ====================
    /** 全局限流 Key：rate:global:{api} */
    public static final String RATE_GLOBAL_PREFIX = "rate:global:";

    /** 租户限流 Key：rate:tenant:{tenantId}:{api} */
    public static final String RATE_TENANT_PREFIX = "rate:tenant:";

    /** 模型限流 Key：rate:model:{modelId} */
    public static final String RATE_MODEL_PREFIX = "rate:model:";

    // ==================== 会话相关 ====================
    /** 用户会话 Key：session:{token} */
    public static final String SESSION_PREFIX = "session:";

    /** 刷新Token Key：refresh:{userId} */
    public static final String REFRESH_TOKEN_PREFIX = "refresh:";

    // ==================== 模型相关 ====================
    /** 模型配置缓存 Key：model:config:{modelId} */
    public static final String MODEL_CONFIG_PREFIX = "model:config:";

    /** 模型健康状态 Key：model:health:{modelId} */
    public static final String MODEL_HEALTH_PREFIX = "model:health:";

    /** 熔断状态 Key：circuit:{modelId} */
    public static final String CIRCUIT_BREAKER_PREFIX = "circuit:";

    // ==================== 分布式锁 ====================
    /** 分布式锁前缀：lock:{业务}:{标识} */
    public static final String LOCK_PREFIX = "lock:";

    /** 幂等Key前缀：idempotent:{messageId} */
    public static final String IDEMPOTENT_PREFIX = "idempotent:";

    // ==================== 工具方法 ====================
    public static String taskStatusKey(String taskId) {
        return TASK_STATUS_PREFIX + taskId;
    }

    public static String quotaKey(Long tenantId, Long userId) {
        return QUOTA_PREFIX + tenantId + ":" + userId;
    }

    public static String modelConfigKey(String modelId) {
        return MODEL_CONFIG_PREFIX + modelId;
    }

    public static String lockKey(String business, String identifier) {
        return LOCK_PREFIX + business + ":" + identifier;
    }
}
