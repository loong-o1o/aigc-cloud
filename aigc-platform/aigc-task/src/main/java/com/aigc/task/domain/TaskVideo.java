package com.aigc.task.domain;

import com.aigc.base.entity.BaseTenantEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 视频生成任务实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("task_video")
public class TaskVideo extends BaseTenantEntity {

    private String taskId;
    private Long userId;
    private String status;
    private String modelId;
    private String prompt;
    private String negativePrompt;
    private String referenceImageUrl;
    private Integer durationSeconds;
    private String resolution;
    private Integer fps;
    private String fileUrl;
    private String thirdPartyTaskId;
    private String errorMessage;
    private String rawError;
    private String traceId;
    private java.time.LocalDateTime finishTime;
}
