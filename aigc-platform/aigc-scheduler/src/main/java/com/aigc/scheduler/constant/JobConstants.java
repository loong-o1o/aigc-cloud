package com.aigc.scheduler.constant;

/**
 * 定时任务常量
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
public final class JobConstants {

    private JobConstants() {
        // 私有构造函数，防止实例化
    }

    // ==================== 任务名称 ====================

    /**
     * 日结算任务
     */
    public static final String JOB_DAILY_SETTLEMENT = "dailyBillingSettlement";

    /**
     * 月结算任务
     */
    public static final String JOB_MONTHLY_SETTLEMENT = "monthlyBillingSettlement";

    /**
     * 配额重置任务
     */
    public static final String JOB_QUOTA_RESET = "resetPeriodQuota";

    /**
     * 超时任务扫描
     */
    public static final String JOB_TIMEOUT_SCAN = "scanTimeoutTasks";

    /**
     * 僵尸任务清理
     */
    public static final String JOB_ZOMBIE_CLEAN = "cleanZombieTasks";

    /**
     * 历史数据归档
     */
    public static final String JOB_ARCHIVE_HISTORY = "archiveHistoryData";

    /**
     * 模型健康检查
     */
    public static final String JOB_MODEL_HEALTH_CHECK = "checkAllModels";

    /**
     * 熔断探测
     */
    public static final String JOB_CIRCUIT_BREAKER_PROBE = "probeCircuitBreaker";

    /**
     * 日报生成
     */
    public static final String JOB_DAILY_REPORT = "generateDailyReport";

    /**
     * 周报生成
     */
    public static final String JOB_WEEKLY_REPORT = "generateWeeklyReport";

    // ==================== 分布式锁Key ====================

    /**
     * 锁Key前缀
     */
    public static final String LOCK_PREFIX = "aigc:scheduler:lock:";

    /**
     * 日结算锁
     */
    public static final String LOCK_DAILY_SETTLEMENT = "daily-settlement";

    /**
     * 月结算锁
     */
    public static final String LOCK_MONTHLY_SETTLEMENT = "monthly-settlement";

    /**
     * 配额重置锁
     */
    public static final String LOCK_QUOTA_RESET = "quota-reset";

    /**
     * 超时扫描锁
     */
    public static final String LOCK_TIMEOUT_SCAN = "timeout-scan";

    /**
     * 僵尸清理锁
     */
    public static final String LOCK_ZOMBIE_CLEAN = "zombie-clean";

    /**
     * 归档锁
     */
    public static final String LOCK_ARCHIVE = "archive";

    /**
     * 健康检查锁
     */
    public static final String LOCK_HEALTH_CHECK = "health-check";

    /**
     * 熔断探测锁
     */
    public static final String LOCK_CIRCUIT_BREAKER_PROBE = "circuit-breaker-probe";

    /**
     * 日报生成锁
     */
    public static final String LOCK_DAILY_REPORT = "daily-report";

    /**
     * 周报生成锁
     */
    public static final String LOCK_WEEKLY_REPORT = "weekly-report";

    // ==================== 任务参数 ====================

    /**
     * 默认超时阈值（分钟）
     */
    public static final int DEFAULT_TIMEOUT_THRESHOLD_MINUTES = 30;

    /**
     * 默认僵尸任务阈值（小时）
     */
    public static final int DEFAULT_ZOMBIE_THRESHOLD_HOURS = 24;

    /**
     * 默认归档保留天数
     */
    public static final int DEFAULT_ARCHIVE_RETENTION_DAYS = 90;

    /**
     * 默认锁超时时间（秒）
     */
    public static final int DEFAULT_LOCK_TIMEOUT_SECONDS = 300;

    // ==================== 结算类型 ====================

    /**
     * 日结算
     */
    public static final String SETTLEMENT_TYPE_DAILY = "DAILY";

    /**
     * 月结算
     */
    public static final String SETTLEMENT_TYPE_MONTHLY = "MONTHLY";
}
