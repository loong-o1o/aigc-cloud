package com.aigc.task.domain;

import com.aigc.base.entity.BaseTenantEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 图像生成任务实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("task_image")
public class TaskImage extends BaseTenantEntity {

    /** 全局唯一任务 ID（雪花算法） */
    private String taskId;

    /** 用户 ID */
    private Long userId;

    /** 任务状态 */
    private String status;

    /** 模型 ID */
    private String modelId;

    /** 图像描述提示词 */
    private String prompt;

    /** 负向提示词 */
    private String negativePrompt;

    /** 图像宽度 */
    private Integer width;

    /** 图像高度 */
    private Integer height;

    /** 生成数量 */
    private Integer n;

    /** 图像风格 */
    private String style;

    /** 生成结果文件 URL（成功时） */
    private String fileUrl;

    /** 第三方任务 ID（运维排查用） */
    private String thirdPartyTaskId;

    /** 中文友好错误提示（失败时） */
    private String errorMessage;

    /** 原始错误信息（运维用） */
    private String rawError;

    /** 链路追踪 ID */
    private String traceId;

    /** 完成时间 */
    private java.time.LocalDateTime finishTime;
}
