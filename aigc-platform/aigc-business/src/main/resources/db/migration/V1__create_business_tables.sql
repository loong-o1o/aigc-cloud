-- aigc-business 数据库初始化脚本
-- 数据库：aigc_business

-- ============================================================
-- 用户表
-- ============================================================
CREATE TABLE IF NOT EXISTS `user` (
    `id`                BIGINT          NOT NULL COMMENT '主键（雪花算法）',
    `phone`             VARCHAR(20)     COMMENT '手机号',
    `email`             VARCHAR(128)    COMMENT '邮箱',
    `username`          VARCHAR(50)     NOT NULL COMMENT '用户名（昵称）',
    `password`          VARCHAR(128)    NOT NULL COMMENT '密码（BCrypt加密）',
    `avatar_url`        VARCHAR(512)    COMMENT '头像URL',
    `status`            VARCHAR(16)     NOT NULL DEFAULT 'ACTIVE' COMMENT '账号状态（ACTIVE/BANNED）',
    `ban_reason`        VARCHAR(256)    COMMENT '封禁原因',
    `ban_time`          DATETIME        COMMENT '封禁时间',
    `last_login_time`   DATETIME        COMMENT '最后登录时间',
    `login_fail_count`  INT             DEFAULT 0 COMMENT '登录失败次数',
    `lock_until`        DATETIME        COMMENT '账号锁定到期时间',
    `tenant_id`         BIGINT          NOT NULL DEFAULT 0 COMMENT '租户ID',
    `create_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `create_by`         BIGINT          DEFAULT NULL,
    `update_by`         BIGINT          DEFAULT NULL,
    `deleted`           TINYINT(1)      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_phone` (`phone`, `deleted`),
    UNIQUE KEY `uk_email` (`email`, `deleted`),
    KEY `idx_tenant_id` (`tenant_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- ============================================================
-- 作品表
-- ============================================================
CREATE TABLE IF NOT EXISTS `works` (
    `id`                BIGINT          NOT NULL COMMENT '主键',
    `user_id`           BIGINT          NOT NULL COMMENT '用户ID',
    `tenant_id`         BIGINT          NOT NULL DEFAULT 0,
    `work_type`         VARCHAR(16)     NOT NULL COMMENT '作品类型（TEXT/IMAGE/AUDIO/VIDEO）',
    `title`             VARCHAR(128)    COMMENT '作品标题',
    `content`           LONGTEXT        COMMENT '作品内容（文本类型）',
    `file_url`          VARCHAR(512)    COMMENT '文件URL（图像/音频/视频）',
    `thumbnail_url`     VARCHAR(512)    COMMENT '缩略图URL',
    `model_id`          VARCHAR(64)     COMMENT '使用的模型ID',
    `prompt`            TEXT            COMMENT '生成提示词',
    `task_id`           VARCHAR(32)     COMMENT '关联任务ID',
    `tags`              VARCHAR(256)    COMMENT '标签（逗号分隔）',
    `remark`            VARCHAR(512)    COMMENT '备注',
    `share_code`        VARCHAR(32)     COMMENT '分享码',
    `share_expire_at`   BIGINT          COMMENT '分享链接过期时间（时间戳）',
    `create_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `create_by`         BIGINT          DEFAULT NULL,
    `update_by`         BIGINT          DEFAULT NULL,
    `deleted`           TINYINT(1)      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_user_type` (`user_id`, `work_type`),
    KEY `idx_task_id` (`task_id`),
    KEY `idx_share_code` (`share_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='作品表';

-- ============================================================
-- 对话历史表（多轮对话）
-- ============================================================
CREATE TABLE IF NOT EXISTS `conversation` (
    `id`            BIGINT          NOT NULL COMMENT '主键',
    `user_id`       BIGINT          NOT NULL,
    `tenant_id`     BIGINT          NOT NULL DEFAULT 0,
    `model_id`      VARCHAR(64)     NOT NULL,
    `title`         VARCHAR(128)    COMMENT '对话标题（取第一条消息前20字）',
    `message_count` INT             DEFAULT 0 COMMENT '消息数量',
    `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `create_by`     BIGINT          DEFAULT NULL,
    `update_by`     BIGINT          DEFAULT NULL,
    `deleted`       TINYINT(1)      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='对话历史表';
