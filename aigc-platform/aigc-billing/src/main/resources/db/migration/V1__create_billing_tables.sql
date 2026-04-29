-- aigc-billing 数据库初始化脚本
-- 数据库：aigc_billing

-- ============================================================
-- 用量记录表
-- ============================================================
CREATE TABLE IF NOT EXISTS `usage_record` (
    `id`            BIGINT          NOT NULL COMMENT '主键',
    `user_id`       BIGINT          NOT NULL COMMENT '用户ID',
    `tenant_id`     BIGINT          NOT NULL DEFAULT 0 COMMENT '租户ID',
    `model_id`      VARCHAR(64)     NOT NULL COMMENT '模型ID',
    `model_type`    VARCHAR(16)     COMMENT '模型类型（TEXT/IMAGE/AUDIO/VIDEO）',
    `billing_mode`  VARCHAR(16)     NOT NULL COMMENT '计费模式（TOKEN/COUNT/RESOURCE）',
    `input_tokens`  INT             DEFAULT 0 COMMENT '输入Token数',
    `output_tokens` INT             DEFAULT 0 COMMENT '输出Token数',
    `call_count`    INT             DEFAULT 1 COMMENT '调用次数',
    `resource_usage` BIGINT         DEFAULT 0 COMMENT '资源消耗量',
    `cost`          DECIMAL(12,6)   DEFAULT 0 COMMENT '费用（元）',
    `task_id`       VARCHAR(32)     COMMENT '关联任务ID',
    `trace_id`      VARCHAR(32)     COMMENT '链路追踪ID',
    `billing_date`  DATE            NOT NULL COMMENT '计费日期',
    `event_id`      VARCHAR(64)     NOT NULL COMMENT '事件ID（幂等键）',
    `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `create_by`     BIGINT          DEFAULT NULL,
    `update_by`     BIGINT          DEFAULT NULL,
    `deleted`       TINYINT(1)      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_event_id` (`event_id`),
    KEY `idx_user_date` (`user_id`, `billing_date`),
    KEY `idx_tenant_date` (`tenant_id`, `billing_date`),
    KEY `idx_task_id` (`task_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用量记录表';

-- ============================================================
-- 配额配置表
-- ============================================================
CREATE TABLE IF NOT EXISTS `quota_config` (
    `id`                BIGINT          NOT NULL COMMENT '主键',
    `user_id`           BIGINT          NOT NULL DEFAULT 0 COMMENT '用户ID（0=租户级）',
    `tenant_id`         BIGINT          NOT NULL DEFAULT 0 COMMENT '租户ID',
    `quota_type`        VARCHAR(16)     NOT NULL COMMENT '配额类型（TENANT/USER/SUB_USER）',
    `model_type`        VARCHAR(16)     NOT NULL DEFAULT 'ALL' COMMENT '模型类型（ALL/TEXT/IMAGE/AUDIO/VIDEO）',
    `token_quota`       BIGINT          DEFAULT -1 COMMENT 'Token配额上限（-1=不限制）',
    `token_used`        BIGINT          DEFAULT 0 COMMENT '已用Token数',
    `call_quota`        BIGINT          DEFAULT -1 COMMENT '调用次数配额上限',
    `call_used`         BIGINT          DEFAULT 0 COMMENT '已用调用次数',
    `period`            VARCHAR(16)     DEFAULT 'MONTHLY' COMMENT '配额周期（DAILY/MONTHLY/TOTAL）',
    `reset_time`        DATETIME        COMMENT '配额重置时间',
    `warning_threshold` INT             DEFAULT 80 COMMENT '预警阈值（百分比）',
    `parent_user_id`    BIGINT          COMMENT '父账户ID（子账户时使用）',
    `create_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `create_by`         BIGINT          DEFAULT NULL,
    `update_by`         BIGINT          DEFAULT NULL,
    `deleted`           TINYINT(1)      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_user_tenant` (`user_id`, `tenant_id`, `model_type`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='配额配置表';

-- ============================================================
-- 计费规则表
-- ============================================================
CREATE TABLE IF NOT EXISTS `billing_rule` (
    `id`                BIGINT          NOT NULL COMMENT '主键',
    `model_id`          VARCHAR(64)     COMMENT '模型ID（精确匹配，优先级高）',
    `model_type`        VARCHAR(16)     COMMENT '模型类型（modelId为空时按类型匹配）',
    `billing_mode`      VARCHAR(16)     NOT NULL COMMENT '计费模式（TOKEN/COUNT/RESOURCE）',
    `input_token_price` DECIMAL(10,6)   DEFAULT 0 COMMENT '输入Token单价（元/千Token）',
    `output_token_price` DECIMAL(10,6)  DEFAULT 0 COMMENT '输出Token单价（元/千Token）',
    `call_price`        DECIMAL(10,6)   DEFAULT 0 COMMENT '每次调用单价（元/次）',
    `resource_price`    DECIMAL(10,6)   DEFAULT 0 COMMENT '资源消耗单价（元/单位）',
    `resource_unit`     VARCHAR(64)     COMMENT '资源单位描述',
    `is_enabled`        TINYINT(1)      NOT NULL DEFAULT 1,
    `create_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `create_by`         BIGINT          DEFAULT NULL,
    `update_by`         BIGINT          DEFAULT NULL,
    `deleted`           TINYINT(1)      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_model_id` (`model_id`),
    KEY `idx_model_type` (`model_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='计费规则表';

-- ============================================================
-- 初始化计费规则（示例数据）
-- ============================================================
INSERT IGNORE INTO `billing_rule`
    (`id`, `model_id`, `model_type`, `billing_mode`, `input_token_price`, `output_token_price`, `call_price`, `is_enabled`)
VALUES
    -- 豆包文本模型（按Token计费）
    (1, 'doubao-pro-32k', 'TEXT', 'TOKEN', 0.0008, 0.0008, 0, 1),
    (2, 'doubao-lite-32k', 'TEXT', 'TOKEN', 0.0003, 0.0003, 0, 1),
    -- 图像生成（按次计费）
    (3, 'doubao-seedream-3-0', 'IMAGE', 'COUNT', 0, 0, 0.04, 1),
    (4, 'wanx2-t2i-turbo', 'IMAGE', 'COUNT', 0, 0, 0.04, 1),
    -- 视频生成（按秒计费）
    (5, 'doubao-seedance-1-0', 'VIDEO', 'RESOURCE', 0, 0, 0, 1),
    -- TTS（按字符计费）
    (6, 'doubao-tts', 'AUDIO', 'RESOURCE', 0, 0, 0, 1);

-- 更新视频和音频的资源单价
UPDATE `billing_rule` SET `resource_price` = 0.1, `resource_unit` = '元/秒' WHERE `id` = 5;
UPDATE `billing_rule` SET `resource_price` = 0.00001, `resource_unit` = '元/字符' WHERE `id` = 6;
