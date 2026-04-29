package com.aigc.billing.dto;

import com.aigc.base.enums.BillingMode;
import com.aigc.base.enums.ModelType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 计费事件（从 RabbitMQ 消费）
 *
 * <p>由 aigc-model 或 aigc-task 在调用完成后发布。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillingEvent {

    /** 事件 ID（幂等键，防止重复计费） */
    private String eventId;

    /** 用户 ID */
    private Long userId;

    /** 租户 ID */
    private Long tenantId;

    /** 模型 ID */
    private String modelId;

    /** 模型类型 */
    private ModelType modelType;

    /** 计费模式 */
    private BillingMode billingMode;

    /** 输入 Token 数（TOKEN 模式） */
    private Integer inputTokens;

    /** 输出 Token 数（TOKEN 模式） */
    private Integer outputTokens;

    /** 调用次数（COUNT 模式） */
    private Integer callCount;

    /** 资源消耗量（RESOURCE 模式） */
    private Long resourceUsage;

    /** 关联任务 ID */
    private String taskId;

    /** 链路追踪 ID */
    private String traceId;

    /** 事件发生时间戳 */
    private Long timestamp;
}
