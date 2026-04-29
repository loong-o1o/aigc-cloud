package com.aigc.scheduler.client;

import com.aigc.base.result.Result;
import com.aigc.scheduler.dto.SettlementResult;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

/**
 * 计费服务Feign客户端
 * <p>
 * 调用aigc-billing服务，执行计费结算相关操作。
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@FeignClient(name = "aigc-billing", path = "/internal/billing", fallback = BillingClientFallback.class)
public interface BillingClient {

    /**
     * 执行日结算
     * <p>
     * 汇总指定日期的用量记录，生成日账单。
     *
     * @param date 结算日期
     * @return 结算结果
     */
    @PostMapping("/settlement/daily")
    Result<SettlementResult> executeDailySettlement(@RequestParam("date") LocalDate date);

    /**
     * 执行月结算
     * <p>
     * 汇总指定月份的日账单，生成月账单。
     *
     * @param year  年份
     * @param month 月份
     * @return 结算结果
     */
    @PostMapping("/settlement/monthly")
    Result<SettlementResult> executeMonthlySettlement(
            @RequestParam("year") int year,
            @RequestParam("month") int month
    );

    /**
     * 重置周期配额
     * <p>
     * 重置所有租户的周期性配额（月度配额）。
     *
     * @return 重置的租户数量
     */
    @PostMapping("/quota/reset-period")
    Result<Integer> resetPeriodQuota();

    /**
     * 获取待结算的租户ID列表
     *
     * @param date 结算日期
     * @return 租户ID列表
     */
    @GetMapping("/settlement/pending-tenants")
    Result<List<Long>> getPendingSettlementTenants(@RequestParam("date") LocalDate date);
}
