package com.aigc.billing.strategy;

import com.aigc.base.enums.BillingMode;
import com.aigc.billing.dto.BillingContext;
import com.aigc.billing.strategy.impl.CountBillingStrategy;
import com.aigc.billing.strategy.impl.ResourceBillingStrategy;
import com.aigc.billing.strategy.impl.TokenBillingStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 计费策略单元测试
 */
@DisplayName("BillingStrategy - 计费策略测试")
class BillingStrategyTest {

    private TokenBillingStrategy tokenStrategy;
    private CountBillingStrategy countStrategy;
    private ResourceBillingStrategy resourceStrategy;
    private BillingStrategyFactory factory;

    @BeforeEach
    void setUp() {
        tokenStrategy = new TokenBillingStrategy();
        countStrategy = new CountBillingStrategy();
        resourceStrategy = new ResourceBillingStrategy();
        factory = new BillingStrategyFactory(List.of(tokenStrategy, countStrategy, resourceStrategy));
    }

    @Test
    @DisplayName("Token 计费：1000输入Token + 500输出Token，单价0.001元/千Token")
    void shouldCalculateTokenBilling() {
        BillingContext context = BillingContext.builder()
                .billingMode(BillingMode.TOKEN)
                .inputTokens(1000)
                .outputTokens(500)
                .inputTokenPrice(new BigDecimal("0.001"))
                .outputTokenPrice(new BigDecimal("0.002"))
                .build();

        BigDecimal cost = tokenStrategy.calculate(context);

        // 1000/1000 * 0.001 + 500/1000 * 0.002 = 0.001 + 0.001 = 0.002
        assertThat(cost).isEqualByComparingTo(new BigDecimal("0.002000"));
    }

    @Test
    @DisplayName("次数计费：1次调用，单价0.04元/次")
    void shouldCalculateCountBilling() {
        BillingContext context = BillingContext.builder()
                .billingMode(BillingMode.COUNT)
                .callCount(1)
                .callPrice(new BigDecimal("0.04"))
                .build();

        BigDecimal cost = countStrategy.calculate(context);

        assertThat(cost).isEqualByComparingTo(new BigDecimal("0.04"));
    }

    @Test
    @DisplayName("资源计费：5秒视频，单价0.1元/秒")
    void shouldCalculateResourceBilling() {
        BillingContext context = BillingContext.builder()
                .billingMode(BillingMode.RESOURCE)
                .resourceUsage(5L)
                .resourcePrice(new BigDecimal("0.1"))
                .build();

        BigDecimal cost = resourceStrategy.calculate(context);

        assertThat(cost).isEqualByComparingTo(new BigDecimal("0.5"));
    }

    @Test
    @DisplayName("Token 为零时费用应为零")
    void shouldReturnZeroWhenNoTokens() {
        BillingContext context = BillingContext.builder()
                .billingMode(BillingMode.TOKEN)
                .inputTokens(0)
                .outputTokens(0)
                .inputTokenPrice(new BigDecimal("0.001"))
                .outputTokenPrice(new BigDecimal("0.002"))
                .build();

        BigDecimal cost = tokenStrategy.calculate(context);
        assertThat(cost).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    @DisplayName("工厂应能按 BillingMode 获取正确策略")
    void factoryShouldReturnCorrectStrategy() {
        assertThat(factory.getStrategy(BillingMode.TOKEN)).isInstanceOf(TokenBillingStrategy.class);
        assertThat(factory.getStrategy(BillingMode.COUNT)).isInstanceOf(CountBillingStrategy.class);
        assertThat(factory.getStrategy(BillingMode.RESOURCE)).isInstanceOf(ResourceBillingStrategy.class);
    }

    @Test
    @DisplayName("次数计费：4张图片，单价0.04元/次")
    void shouldCalculateMultipleCountBilling() {
        BillingContext context = BillingContext.builder()
                .billingMode(BillingMode.COUNT)
                .callCount(4)
                .callPrice(new BigDecimal("0.04"))
                .build();

        BigDecimal cost = countStrategy.calculate(context);
        assertThat(cost).isEqualByComparingTo(new BigDecimal("0.16"));
    }
}
