package com.aigc.file.domain;

import com.aigc.base.entity.BaseTenantEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 文件元数据实体
 *
 * <p>记录上传到 TOS 的每个文件的元信息，
 * 支持按 taskId 查询关联文件列表。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("file_metadata")
public class FileMetadata extends BaseTenantEntity {

    /** 文件唯一 Key（TOS 对象 Key，如 aigc/image/2026/04/27/{taskId}/result.jpg） */
    private String fileKey;

    /** 原始文件名 */
    private String originalName;

    /** 文件大小（字节） */
    private Long fileSize;

    /** MIME 类型（如 image/jpeg） */
    private String contentType;

    /** 文件扩展名（如 jpg） */
    private String extension;

    /** TOS Bucket 名称 */
    private String bucket;

    /** 关联任务 ID */
    private String taskId;

    /** 上传用户 ID */
    private Long userId;

    /** 访问权限（PUBLIC / PRIVATE） */
    private String accessLevel;

    /** 文件访问 URL（公开文件的永久 URL，私有文件为空） */
    private String accessUrl;
}
