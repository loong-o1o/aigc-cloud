package com.aigc.business.domain;

import com.aigc.base.entity.BaseTenantEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 作品实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("works")
public class Works extends BaseTenantEntity {

    /** 用户 ID */
    private Long userId;

    /** 作品类型（TEXT/IMAGE/AUDIO/VIDEO） */
    private String workType;

    /** 作品标题 */
    private String title;

    /** 作品内容（文本类型） */
    private String content;

    /** 文件 URL（图像/音频/视频） */
    private String fileUrl;

    /** 缩略图 URL */
    private String thumbnailUrl;

    /** 使用的模型 ID */
    private String modelId;

    /** 生成提示词 */
    private String prompt;

    /** 关联任务 ID */
    private String taskId;

    /** 标签（逗号分隔） */
    private String tags;

    /** 备注 */
    private String remark;

    /** 分享码（生成分享链接时使用） */
    private String shareCode;

    /** 分享链接过期时间（时间戳） */
    private Long shareExpireAt;
}
