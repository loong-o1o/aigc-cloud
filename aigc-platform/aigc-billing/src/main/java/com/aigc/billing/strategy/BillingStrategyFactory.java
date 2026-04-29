package com.aigc.billing.strategy;

import com.aigc.base.enums.BillingMode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 计费策略工厂
 *
 * <p>通过 Spring 自动注入所有 {@link BillingStrategy} 实现，
 * 按 {@link BillingMode} 注册到内部 Map，运行时按需获取。
 */
@Slf4j
@Component
public class BillingStrategyFactory {

    private final Map<BillingMode, BillingStrategy> strategyMap;

    public BillingStrategyFactory(List<BillingStrategy> strategies) {
        strategyMap = strategies.stream()
                .collect(Collectors.toMap(BillingStrategy::supportedMode, s -> s));
        log.info("[BillingStrategyFactory] Registered strategies: {}", strategyMap.keySet());
    }

    /**
     * 获取对应计费模式的策略
     *
     * @param mode 计费模式
     * @return 计费策略实现
     * @throws IllegalArgumentException 若未找到对应策略
     */
    public BillingStrategy getStrategy(BillingMode mode) {
        BillingStrategy strategy = strategyMap.get(mode);
        if (strategy == null) {
            throw new IllegalArgumentException("No billing strategy found for mode: " + mode);
        }
        return strategy;
    }
}
