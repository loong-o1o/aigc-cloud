-- aigc-file 数据库初始化脚本
-- 数据库：aigc_file

CREATE TABLE IF NOT EXISTS `file_metadata` (
    `id`            BIGINT          NOT NULL COMMENT '主键（雪花算法）',
    `file_key`      VARCHAR(512)    NOT NULL COMMENT 'TOS 对象 Key（路径）',
    `original_name` VARCHAR(256)    COMMENT '原始文件名',
    `file_size`     BIGINT          COMMENT '文件大小（字节）',
    `content_type`  VARCHAR(128)    COMMENT 'MIME 类型',
    `extension`     VARCHAR(16)     COMMENT '文件扩展名',
    `bucket`        VARCHAR(64)     NOT NULL COMMENT 'TOS Bucket 名称',
    `task_id`       VARCHAR(32)     COMMENT '关联任务 ID',
    `user_id`       BIGINT          COMMENT '上传用户 ID',
    `tenant_id`     BIGINT          NOT NULL DEFAULT 0 COMMENT '租户 ID',
    `access_level`  VARCHAR(16)     NOT NULL DEFAULT 'PRIVATE' COMMENT '访问权限（PUBLIC/PRIVATE）',
    `access_url`    VARCHAR(512)    COMMENT '公开文件的永久访问 URL',
    `create_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    `update_time`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    `create_by`     BIGINT          DEFAULT NULL,
    `update_by`     BIGINT          DEFAULT NULL,
    `deleted`       TINYINT(1)      NOT NULL DEFAULT 0,
    PRIMARY KEY (`id`),
    KEY `idx_task_id` (`task_id`),
    KEY `idx_user_id` (`user_id`),
    KEY `idx_tenant_id` (`tenant_id`),
    KEY `idx_file_key` (`file_key`(255))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='文件元数据表';
