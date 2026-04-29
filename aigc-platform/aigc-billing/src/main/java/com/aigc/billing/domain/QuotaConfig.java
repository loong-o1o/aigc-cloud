package com.aigc.billing.domain;

import com.aigc.base.entity.BaseTenantEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 配额配置实体
 *
 * <p>存储租户/用户的配额上限和当前用量。
 * 支持多维度配额：Token 数、调用次数、资源消耗。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("quota_config")
public class QuotaConfig extends BaseTenantEntity {

    /** 用户 ID（0 表示租户级配额） */
    private Long userId;

    /** 配额类型（TENANT/USER/SUB_USER） */
    private String quotaType;

    /** 模型类型（ALL/TEXT/IMAGE/AUDIO/VIDEO） */
    private String modelType;

    /** Token 配额上限（-1 表示不限制） */
    private Long tokenQuota;

    /** 已用 Token 数 */
    private Long tokenUsed;

    /** 调用次数配额上限（-1 表示不限制） */
    private Long callQuota;

    /** 已用调用次数 */
    private Long callUsed;

    /** 配额周期（DAILY/MONTHLY/TOTAL） */
    private String period;

    /** 配额重置时间 */
    private LocalDateTime resetTime;

    /** 预警阈值（百分比，如 80 表示用量达到 80% 时预警） */
    private Integer warningThreshold;

    /** 父账户 ID（子账户时使用） */
    private Long parentUserId;
}
