package com.aigc.billing.dto;

import com.aigc.base.enums.BillingMode;
import com.aigc.base.enums.ModelType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 计费上下文（传递给计费策略的参数）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BillingContext {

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

    /** 调用次数（COUNT 模式，通常为 1） */
    @Builder.Default
    private Integer callCount = 1;

    /** 资源消耗量（RESOURCE 模式：图像=像素数，视频=秒数，音频=字符数） */
    private Long resourceUsage;

    /** 输入 Token 单价（元/千 Token） */
    private BigDecimal inputTokenPrice;

    /** 输出 Token 单价（元/千 Token） */
    private BigDecimal outputTokenPrice;

    /** 每次调用单价（元/次） */
    private BigDecimal callPrice;

    /** 资源消耗单价（元/单位） */
    private BigDecimal resourcePrice;
}
