package com.aigc.scheduler.client;

import com.aigc.base.result.Result;
import com.aigc.scheduler.dto.SettlementResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

/**
 * BillingClient 降级实现
 */
@Slf4j
@Component
public class BillingClientFallback implements BillingClient {

    @Override
    public Result<SettlementResult> executeDailySettlement(LocalDate date) {
        log.warn("BillingClient.executeDailySettlement 降级, date={}", date);
        return Result.success(null);
    }

    @Override
    public Result<SettlementResult> executeMonthlySettlement(int year, int month) {
        log.warn("BillingClient.executeMonthlySettlement 降级, year={}, month={}", year, month);
        return Result.success(null);
    }

    @Override
    public Result<Integer> resetPeriodQuota() {
        log.warn("BillingClient.resetPeriodQuota 降级");
        return Result.success(0);
    }

    @Override
    public Result<List<Long>> getPendingSettlementTenants(LocalDate date) {
        log.warn("BillingClient.getPendingSettlementTenants 降级, date={}", date);
        return Result.success(Collections.emptyList());
    }
}
