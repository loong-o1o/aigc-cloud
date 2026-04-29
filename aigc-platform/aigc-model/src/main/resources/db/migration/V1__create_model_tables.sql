-- aigc-model 数据库初始化脚本
-- 数据库：aigc_model

-- ============================================================
-- 模型配置表
-- ============================================================
CREATE TABLE IF NOT EXISTS `model_config` (
    `id`                BIGINT          NOT NULL COMMENT '主键（雪花算法）',
    `model_id`          VARCHAR(64)     NOT NULL COMMENT '平台内部模型ID（如 doubao-pro-32k）',
    `model_name`        VARCHAR(128)    NOT NULL COMMENT '模型显示名称',
    `provider`          VARCHAR(32)     NOT NULL COMMENT '厂商标识（volcengine/aliyun/openai/private）',
    `model_type`        VARCHAR(16)     NOT NULL COMMENT '模型类型（TEXT/IMAGE/AUDIO/VIDEO）',
    `api_endpoint`      VARCHAR(256)    DEFAULT NULL COMMENT '厂商API地址（为空时使用适配器默认地址）',
    `api_key`           VARCHAR(512)    NOT NULL COMMENT 'API Key（AES-GCM加密存储）',
    `model_version`     VARCHAR(64)     NOT NULL COMMENT '厂商模型版本号（如 doubao-pro-32k-240615）',
    `weight`            INT             NOT NULL DEFAULT 100 COMMENT '路由权重（越高被选中概率越大）',
    `is_enabled`        TINYINT(1)      NOT NULL DEFAULT 1 COMMENT '是否启用（1=启用，0=禁用）',
    `fallback_model_id` VARCHAR(64)     DEFAULT NULL COMMENT '备用模型ID（此模型熔断时自动切换）',
    `max_retries`       INT             NOT NULL DEFAULT 3 COMMENT '最大重试次数',
    `timeout_seconds`   INT             NOT NULL DEFAULT 30 COMMENT '调用超时时间（秒）',
    `tenant_id`         BIGINT          NOT NULL DEFAULT 0 COMMENT '租户ID（0=平台级，非0=租户私有）',
    `create_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `create_by`         BIGINT          DEFAULT NULL COMMENT '创建人ID',
    `update_by`         BIGINT          DEFAULT NULL COMMENT '更新人ID',
    `deleted`           TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '逻辑删除（0=正常，1=已删除）',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_model_id` (`model_id`, `deleted`),
    KEY `idx_provider_type` (`provider`, `model_type`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='模型配置表';

-- ============================================================
-- 参数映射规则表
-- ============================================================
CREATE TABLE IF NOT EXISTS `param_mapping` (
    `id`                BIGINT          NOT NULL COMMENT '主键',
    `model_id`          VARCHAR(64)     NOT NULL COMMENT '关联模型ID',
    `unified_param`     VARCHAR(64)     NOT NULL COMMENT '统一参数名（如 maxTokens）',
    `vendor_param`      VARCHAR(128)    NOT NULL COMMENT '厂商参数路径（如 parameters.max_tokens）',
    `transform_rule`    TEXT            DEFAULT NULL COMMENT '转换规则（JSON格式，可选）',
    `create_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `create_by`         BIGINT          DEFAULT NULL,
    `update_by`         BIGINT          DEFAULT NULL,
    `deleted`           TINYINT(1)      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_model_id` (`model_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='参数映射规则表';

-- ============================================================
-- 初始化示例数据（开发环境）
-- ============================================================

-- 豆包文本模型（火山引擎）
INSERT IGNORE INTO `model_config`
    (`id`, `model_id`, `model_name`, `provider`, `model_type`, `api_key`, `model_version`, `weight`, `is_enabled`, `fallback_model_id`, `tenant_id`)
VALUES
    (1, 'doubao-pro-32k', '豆包 Pro 32K', 'volcengine', 'TEXT', 'ENCRYPTED_API_KEY_PLACEHOLDER', 'doubao-pro-32k-240615', 100, 1, 'doubao-lite-32k', 0),
    (2, 'doubao-lite-32k', '豆包 Lite 32K', 'volcengine', 'TEXT', 'ENCRYPTED_API_KEY_PLACEHOLDER', 'doubao-lite-32k-240615', 50, 1, NULL, 0),
    (3, 'doubao-seedream-3-0', '豆包图像生成', 'volcengine', 'IMAGE', 'ENCRYPTED_API_KEY_PLACEHOLDER', 'doubao-seedream-3-0-t2i-250415', 100, 1, 'wanx2-t2i-turbo', 0),
    (4, 'doubao-seedance-1-0', '豆包视频生成', 'volcengine', 'VIDEO', 'ENCRYPTED_API_KEY_PLACEHOLDER', 'doubao-seedance-1-0-lite-250528', 100, 1, NULL, 0),
    (5, 'doubao-tts', '豆包语音合成', 'volcengine', 'AUDIO', 'ENCRYPTED_API_KEY_PLACEHOLDER', 'doubao-tts', 100, 1, NULL, 0),
    (6, 'wanx2-t2i-turbo', '通义万相图像生成', 'aliyun', 'IMAGE', 'ENCRYPTED_API_KEY_PLACEHOLDER', 'wanx2.1-t2i-turbo', 80, 1, NULL, 0);
