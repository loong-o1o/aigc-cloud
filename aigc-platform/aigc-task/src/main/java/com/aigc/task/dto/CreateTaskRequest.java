package com.aigc.task.dto;

import com.aigc.task.enums.TaskType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * 创建任务请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTaskRequest {

    /** 任务类型 */
    private TaskType taskType;

    /** 模型 ID */
    private String modelId;

    /** 用户 ID */
    private Long userId;

    /** 租户 ID */
    private Long tenantId;

    /** 链路追踪 ID */
    private String traceId;

    /**
     * 任务参数（根据 taskType 不同而不同）
     *
     * <p>IMAGE: prompt, width, height, n, style, negativePrompt
     * <p>VIDEO: prompt, durationSeconds, resolution
     * <p>AUDIO: text, voiceId, speed, format
     */
    private Map<String, Object> params;
}
