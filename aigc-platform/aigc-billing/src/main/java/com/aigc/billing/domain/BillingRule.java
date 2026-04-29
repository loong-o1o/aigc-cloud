package com.aigc.billing.domain;

import com.aigc.base.entity.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;

/**
 * 计费规则实体
 *
 * <p>定义各模型的计费单价，支持按 Token、次数、资源消耗计费。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("billing_rule")
public class BillingRule extends BaseEntity {

    /** 模型 ID（精确匹配，优先级高于 modelType） */
    private String modelId;

    /** 模型类型（TEXT/IMAGE/AUDIO/VIDEO，modelId 为空时按类型匹配） */
    private String modelType;

    /** 计费模式（TOKEN/COUNT/RESOURCE） */
    private String billingMode;

    /** 输入 Token 单价（元/千 Token，TOKEN 模式） */
    private BigDecimal inputTokenPrice;

    /** 输出 Token 单价（元/千 Token，TOKEN 模式） */
    private BigDecimal outputTokenPrice;

    /** 每次调用单价（元/次，COUNT 模式） */
    private BigDecimal callPrice;

    /** 资源消耗单价（元/单位，RESOURCE 模式） */
    private BigDecimal resourcePrice;

    /** 资源单位描述（如 "元/百万像素"、"元/秒"） */
    private String resourceUnit;

    /** 是否启用 */
    private Integer isEnabled;
}
