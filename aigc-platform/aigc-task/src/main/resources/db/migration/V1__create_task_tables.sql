-- aigc-task 数据库初始化脚本
-- 数据库：aigc_task

-- ============================================================
-- 图像生成任务表
-- ============================================================
CREATE TABLE IF NOT EXISTS `task_image` (
    `id`                    BIGINT          NOT NULL COMMENT '主键',
    `task_id`               VARCHAR(32)     NOT NULL COMMENT '全局唯一任务ID（雪花算法）',
    `user_id`               BIGINT          NOT NULL COMMENT '用户ID',
    `tenant_id`             BIGINT          NOT NULL DEFAULT 0 COMMENT '租户ID',
    `status`                VARCHAR(16)     NOT NULL DEFAULT 'PENDING' COMMENT '任务状态',
    `model_id`              VARCHAR(64)     NOT NULL COMMENT '模型ID',
    `prompt`                TEXT            COMMENT '图像描述提示词',
    `negative_prompt`       TEXT            COMMENT '负向提示词',
    `width`                 INT             DEFAULT 1024 COMMENT '图像宽度',
    `height`                INT             DEFAULT 1024 COMMENT '图像高度',
    `n`                     INT             DEFAULT 1 COMMENT '生成数量',
    `style`                 VARCHAR(64)     COMMENT '图像风格',
    `file_url`              VARCHAR(512)    COMMENT '生成结果文件URL',
    `third_party_task_id`   VARCHAR(128)    COMMENT '第三方任务ID（运维排查用）',
    `error_message`         TEXT            COMMENT '中文友好错误提示',
    `raw_error`             TEXT            COMMENT '原始错误信息（运维用）',
    `trace_id`              VARCHAR(32)     COMMENT '链路追踪ID',
    `finish_time`           DATETIME        COMMENT '完成时间',
    `create_time`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `create_by`             BIGINT          DEFAULT NULL,
    `update_by`             BIGINT          DEFAULT NULL,
    `deleted`               TINYINT(1)      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_task_id` (`task_id`),
    KEY `idx_user_id_status` (`user_id`, `status`),
    KEY `idx_tenant_id` (`tenant_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图像生成任务表';

-- ============================================================
-- 视频生成任务表
-- ============================================================
CREATE TABLE IF NOT EXISTS `task_video` (
    `id`                    BIGINT          NOT NULL COMMENT '主键',
    `task_id`               VARCHAR(32)     NOT NULL COMMENT '全局唯一任务ID',
    `user_id`               BIGINT          NOT NULL,
    `tenant_id`             BIGINT          NOT NULL DEFAULT 0,
    `status`                VARCHAR(16)     NOT NULL DEFAULT 'PENDING',
    `model_id`              VARCHAR(64)     NOT NULL,
    `prompt`                TEXT,
    `negative_prompt`       TEXT,
    `reference_image_url`   VARCHAR(512)    COMMENT '参考图像URL（图生视频）',
    `duration_seconds`      INT             DEFAULT 5 COMMENT '视频时长（秒）',
    `resolution`            VARCHAR(32)     DEFAULT '1280x720',
    `fps`                   INT             DEFAULT 24,
    `file_url`              VARCHAR(512),
    `third_party_task_id`   VARCHAR(128),
    `error_message`         TEXT,
    `raw_error`             TEXT,
    `trace_id`              VARCHAR(32),
    `finish_time`           DATETIME,
    `create_time`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `create_by`             BIGINT          DEFAULT NULL,
    `update_by`             BIGINT          DEFAULT NULL,
    `deleted`               TINYINT(1)      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_task_id` (`task_id`),
    KEY `idx_user_id_status` (`user_id`, `status`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='视频生成任务表';

-- ============================================================
-- 音频（TTS）任务表
-- ============================================================
CREATE TABLE IF NOT EXISTS `task_audio` (
    `id`                    BIGINT          NOT NULL COMMENT '主键',
    `task_id`               VARCHAR(32)     NOT NULL COMMENT '全局唯一任务ID',
    `user_id`               BIGINT          NOT NULL,
    `tenant_id`             BIGINT          NOT NULL DEFAULT 0,
    `status`                VARCHAR(16)     NOT NULL DEFAULT 'PENDING',
    `model_id`              VARCHAR(64)     NOT NULL,
    `text`                  TEXT            COMMENT '待转换文本',
    `voice_id`              VARCHAR(64)     COMMENT '音色ID',
    `speed`                 DOUBLE          DEFAULT 1.0 COMMENT '语速',
    `volume`                DOUBLE          DEFAULT 1.0 COMMENT '音量',
    `pitch`                 INT             DEFAULT 0 COMMENT '音调',
    `format`                VARCHAR(8)      DEFAULT 'mp3' COMMENT '输出格式',
    `file_url`              VARCHAR(512),
    `third_party_task_id`   VARCHAR(128),
    `error_message`         TEXT,
    `raw_error`             TEXT,
    `trace_id`              VARCHAR(32),
    `finish_time`           DATETIME,
    `create_time`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`           DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `create_by`             BIGINT          DEFAULT NULL,
    `update_by`             BIGINT          DEFAULT NULL,
    `deleted`               TINYINT(1)      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_task_id` (`task_id`),
    KEY `idx_user_id_status` (`user_id`, `status`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='音频TTS任务表';
