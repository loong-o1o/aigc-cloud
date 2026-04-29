package com.aigc.billing.domain;

import com.aigc.base.entity.BaseTenantEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 用量记录实体
 *
 * <p>每次模型调用完成后，由计费事件消费者写入一条记录。
 * 是账单汇总和配额扣减的数据来源。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("usage_record")
public class UsageRecord extends BaseTenantEntity {

    /** 用户 ID */
    private Long userId;

    /** 模型 ID */
    private String modelId;

    /** 模型类型（TEXT/IMAGE/AUDIO/VIDEO） */
    private String modelType;

    /** 计费模式（TOKEN/COUNT/RESOURCE） */
    private String billingMode;

    /** 输入 Token 数（文本模型） */
    private Integer inputTokens;

    /** 输出 Token 数（文本模型） */
    private Integer outputTokens;

    /** 调用次数（通常为 1） */
    private Integer callCount;

    /** 资源消耗量（图像：像素数；视频：秒数；音频：字符数） */
    private Long resourceUsage;

    /** 本次调用费用（单位：分） */
    private BigDecimal cost;

    /** 关联任务 ID */
    private String taskId;

    /** 链路追踪 ID */
    private String traceId;

    /** 计费日期（用于按日汇总） */
    private LocalDate billingDate;

    /** 事件 ID（幂等键，防止重复计费） */
    private String eventId;
}
