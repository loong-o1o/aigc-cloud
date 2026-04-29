package com.aigc.task.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 任务状态查询响应
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskStatusResponse {

    /** 任务 ID */
    private String taskId;

    /** 任务类型 */
    private String taskType;

    /** 任务状态 */
    private String status;

    /** 进度（0-100） */
    private Integer progress;

    /** 结果文件 URL（成功时） */
    private String fileUrl;

    /** 中文友好错误提示（失败时，用户可见） */
    private String errorMessage;

    /** 第三方任务 ID（运维排查用，仅管理员可见） */
    private String thirdPartyTaskId;

    /** 创建时间（毫秒时间戳） */
    private Long createTime;

    /** 完成时间（毫秒时间戳） */
    private Long finishTime;
}
