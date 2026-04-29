package com.aigc.billing.strategy.impl;

import com.aigc.base.enums.BillingMode;
import com.aigc.billing.dto.BillingContext;
import com.aigc.billing.strategy.BillingStrategy;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 次数计费策略
 *
 * <p>按调用次数计费，适用于图像生成等按次收费的模型。
 * 费用 = callCount * callPrice
 */
@Component
public class CountBillingStrategy implements BillingStrategy {

    @Override
    public BigDecimal calculate(BillingContext context) {
        if (context.getCallPrice() == null) {
            return BigDecimal.ZERO;
        }
        int count = context.getCallCount() != null ? context.getCallCount() : 1;
        return context.getCallPrice()
                .multiply(new BigDecimal(count))
                .setScale(6, RoundingMode.HALF_UP);
    }

    @Override
    public BillingMode supportedMode() {
        return BillingMode.COUNT;
    }
}
