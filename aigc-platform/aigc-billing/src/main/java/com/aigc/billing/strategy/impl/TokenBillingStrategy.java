package com.aigc.billing.strategy.impl;

import com.aigc.base.enums.BillingMode;
import com.aigc.billing.dto.BillingContext;
import com.aigc.billing.strategy.BillingStrategy;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Token 计费策略
 *
 * <p>按输入/输出 Token 数计费，适用于文本生成模型。
 * 费用 = (inputTokens / 1000) * inputTokenPrice + (outputTokens / 1000) * outputTokenPrice
 */
@Component
public class TokenBillingStrategy implements BillingStrategy {

    private static final BigDecimal THOUSAND = new BigDecimal("1000");

    @Override
    public BigDecimal calculate(BillingContext context) {
        BigDecimal inputCost = BigDecimal.ZERO;
        BigDecimal outputCost = BigDecimal.ZERO;

        if (context.getInputTokens() != null && context.getInputTokens() > 0
                && context.getInputTokenPrice() != null) {
            inputCost = new BigDecimal(context.getInputTokens())
                    .divide(THOUSAND, 6, RoundingMode.HALF_UP)
                    .multiply(context.getInputTokenPrice());
        }

        if (context.getOutputTokens() != null && context.getOutputTokens() > 0
                && context.getOutputTokenPrice() != null) {
            outputCost = new BigDecimal(context.getOutputTokens())
                    .divide(THOUSAND, 6, RoundingMode.HALF_UP)
                    .multiply(context.getOutputTokenPrice());
        }

        return inputCost.add(outputCost).setScale(6, RoundingMode.HALF_UP);
    }

    @Override
    public BillingMode supportedMode() {
        return BillingMode.TOKEN;
    }
}
