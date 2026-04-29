package com.aigc.billing.strategy.impl;

import com.aigc.base.enums.BillingMode;
import com.aigc.billing.dto.BillingContext;
import com.aigc.billing.strategy.BillingStrategy;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 资源消耗计费策略
 *
 * <p>按资源消耗量计费，适用于视频生成（按秒）、音频（按字符数）等。
 * 费用 = resourceUsage * resourcePrice
 */
@Component
public class ResourceBillingStrategy implements BillingStrategy {

    @Override
    public BigDecimal calculate(BillingContext context) {
        if (context.getResourcePrice() == null || context.getResourceUsage() == null) {
            return BigDecimal.ZERO;
        }
        return context.getResourcePrice()
                .multiply(new BigDecimal(context.getResourceUsage()))
                .setScale(6, RoundingMode.HALF_UP);
    }

    @Override
    public BillingMode supportedMode() {
        return BillingMode.RESOURCE;
    }
}
