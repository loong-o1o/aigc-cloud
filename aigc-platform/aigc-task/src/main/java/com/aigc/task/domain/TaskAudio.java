package com.aigc.task.domain;

import com.aigc.base.entity.BaseTenantEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 音频（TTS）任务实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("task_audio")
public class TaskAudio extends BaseTenantEntity {

    private String taskId;
    private Long userId;
    private String status;
    private String modelId;
    private String text;
    private String voiceId;
    private Double speed;
    private Double volume;
    private Integer pitch;
    private String format;
    private String fileUrl;
    private String thirdPartyTaskId;
    private String errorMessage;
    private String rawError;
    private String traceId;
    private java.time.LocalDateTime finishTime;
}
