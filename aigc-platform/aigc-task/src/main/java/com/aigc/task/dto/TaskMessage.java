package com.aigc.task.dto;

import com.aigc.task.enums.TaskType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * RabbitMQ 任务消息体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaskMessage {

    /** 消息幂等键（等于 taskId） */
    private String messageId;

    /** 任务 ID */
    private String taskId;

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

    /** 任务参数 */
    private Map<String, Object> params;

    /** 消息发送时间戳 */
    private Long timestamp;
}
