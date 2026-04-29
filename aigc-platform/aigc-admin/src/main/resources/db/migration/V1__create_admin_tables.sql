-- aigc-admin 数据库初始化脚本
-- 数据库：aigc_admin

-- ============================================================
-- 管理员用户表
-- ============================================================
CREATE TABLE IF NOT EXISTS `admin_user` (
    `id`                BIGINT          NOT NULL COMMENT '主键',
    `account`           VARCHAR(64)     NOT NULL COMMENT '登录账号',
    `password`          VARCHAR(128)    NOT NULL COMMENT '密码（BCrypt加密）',
    `display_name`      VARCHAR(64)     COMMENT '显示名称',
    `role`              VARCHAR(32)     NOT NULL DEFAULT 'ADMIN' COMMENT '角色（SUPER_ADMIN/ADMIN/OPERATOR）',
    `status`            VARCHAR(16)     NOT NULL DEFAULT 'ACTIVE' COMMENT '账号状态（ACTIVE/DISABLED）',
    `last_login_time`   DATETIME        COMMENT '最后登录时间',
    `last_login_ip`     VARCHAR(64)     COMMENT '最后登录IP',
    `create_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `create_by`         BIGINT          DEFAULT NULL,
    `update_by`         BIGINT          DEFAULT NULL,
    `deleted`           TINYINT(1)      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_account` (`account`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='管理员用户表';

-- ============================================================
-- 管理员操作日志表
-- ============================================================
CREATE TABLE IF NOT EXISTS `admin_operation_log` (
    `id`            BIGINT          NOT NULL COMMENT '主键',
    `admin_id`      BIGINT          COMMENT '管理员ID',
    `admin_account` VARCHAR(64)     COMMENT '管理员账号',
    `operation`     VARCHAR(128)    COMMENT '操作描述',
    `method`        VARCHAR(16)     COMMENT '请求方法',
    `request_path`  VARCHAR(256)    COMMENT '请求路径',
    `request_params` TEXT           COMMENT '请求参数（脱敏）',
    `result`        VARCHAR(16)     COMMENT '操作结果（SUCCESS/FAILED）',
    `error_message` TEXT            COMMENT '错误信息',
    `client_ip`     VARCHAR(64)     COMMENT '客户端IP',
    `cost_ms`       BIGINT          COMMENT '耗时（毫秒）',
    `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `create_by`     BIGINT          DEFAULT NULL,
    `update_by`     BIGINT          DEFAULT NULL,
    `deleted`       TINYINT(1)      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_admin_id` (`admin_id`),
    KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='管理员操作日志表';

-- ============================================================
-- 初始化超级管理员（密码：Admin@123456，BCrypt加密）
-- ============================================================
INSERT IGNORE INTO `admin_user` (`id`, `account`, `password`, `display_name`, `role`, `status`)
VALUES (1, 'superadmin',
        '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EH',
        '超级管理员', 'SUPER_ADMIN', 'ACTIVE');
-- 注意：生产环境请立即修改默认密码
