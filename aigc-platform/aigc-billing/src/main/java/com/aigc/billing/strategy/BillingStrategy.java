package com.aigc.billing.strategy;

import com.aigc.base.enums.BillingMode;
import com.aigc.billing.dto.BillingContext;

import java.math.BigDecimal;

/**
 * 计费策略接口（策略模式）
 *
 * <p>每种计费模式实现此接口，通过 {@link BillingStrategyFactory} 按需获取。
 */
public interface BillingStrategy {

    /**
     * 计算本次调用费用
     *
     * @param context 计费上下文（含 Token 数、调用次数、资源消耗等）
     * @return 费用（单位：元，精确到小数点后6位）
     */
    BigDecimal calculate(BillingContext context);

    /**
     * 支持的计费模式
     */
    BillingMode supportedMode();
}
