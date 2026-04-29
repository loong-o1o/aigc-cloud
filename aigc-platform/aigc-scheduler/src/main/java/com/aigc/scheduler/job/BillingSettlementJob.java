package com.aigc.scheduler.job;

import com.aigc.base.result.Result;
import com.aigc.scheduler.client.BillingClient;
import com.aigc.scheduler.constant.JobConstants;
import com.aigc.scheduler.dto.JobExecutionContext;
import com.aigc.scheduler.dto.SettlementResult;
import com.aigc.scheduler.service.DistributedLockService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/**
 * 计费结算定时任务
 * <p>
 * 负责执行计费相关的定时任务：
 * <ul>
 *     <li>日结算：每天凌晨1点执行，汇总前一天的用量生成日账单</li>
 *     <li>月结算：每月1号凌晨2点执行，汇总上月日账单生成月账单</li>
 *     <li>配额重置：每月1号凌晨3点执行，重置所有租户的月度配额</li>
 * </ul>
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BillingSettlementJob {

    private final BillingClient billingClient;
    private final DistributedLockService lockService;

    /**
     * 日结算任务
     * <p>
     * 汇总前一天的用量记录，生成日账单。
     * 使用分布式锁防止重复执行。
     *
     * @param param 任务参数（可选，指定结算日期，格式：yyyy-MM-dd）
     */
    @XxlJob(JobConstants.JOB_DAILY_SETTLEMENT)
    public void dailySettlement(String param) {
        JobExecutionContext context = JobExecutionContext.create(JobConstants.JOB_DAILY_SETTLEMENT, param);
        XxlJobHelper.log("开始执行日结算任务，参数: {}", param);

        // 确定结算日期（默认为昨天）
        LocalDate settlementDate = parseDate(param, LocalDate.now().minusDays(1));
        context.addAttribute("settlementDate", settlementDate);

        // 获取分布式锁
        String lockKey = JobConstants.LOCK_DAILY_SETTLEMENT + ":" + settlementDate;
        boolean executed = lockService.executeWithLock(lockKey, JobConstants.DEFAULT_LOCK_TIMEOUT_SECONDS, () -> {
            try {
                XxlJobHelper.log("获取锁成功，开始执行日结算: {}", settlementDate);

                Result<SettlementResult> result = billingClient.executeDailySettlement(settlementDate);

                if (result.isSuccess() && result.getData() != null) {
                    SettlementResult settlement = result.getData();
                    context.addAttribute("processedTenants", settlement.getProcessedTenants());
                    context.addAttribute("generatedBills", settlement.getGeneratedBills());
                    context.addAttribute("totalAmount", settlement.getTotalAmount());

                    String message = String.format("日结算完成: 日期=%s, 租户数=%d, 账单数=%d, 总金额=%s",
                            settlementDate, settlement.getProcessedTenants(),
                            settlement.getGeneratedBills(), settlement.getTotalAmount());
                    context.markSuccess(message);
                    XxlJobHelper.log(message);
                } else {
                    String errorMsg = "日结算失败: " + (result.getMessage() != null ? result.getMessage() : "未知错误");
                    context.markFailure(errorMsg);
                    XxlJobHelper.log(errorMsg);
                    XxlJobHelper.handleFail(errorMsg);
                }
            } catch (Exception e) {
                String errorMsg = "日结算异常: " + e.getMessage();
                context.markFailure(errorMsg);
                log.error("日结算任务执行异常", e);
                XxlJobHelper.log(errorMsg);
                XxlJobHelper.handleFail(errorMsg);
            }
        });

        if (!executed) {
            String skipMsg = "日结算任务跳过执行（锁被其他实例持有）: " + settlementDate;
            context.markSuccess(skipMsg);
            XxlJobHelper.log(skipMsg);
        }

        log.info("日结算任务执行完成: {}", context);
    }

    /**
     * 月结算任务
     * <p>
     * 汇总上月的日账单，生成月账单。
     *
     * @param param 任务参数（可选，指定年月，格式：yyyy-MM）
     */
    @XxlJob(JobConstants.JOB_MONTHLY_SETTLEMENT)
    public void monthlySettlement(String param) {
        JobExecutionContext context = JobExecutionContext.create(JobConstants.JOB_MONTHLY_SETTLEMENT, param);
        XxlJobHelper.log("开始执行月结算任务，参数: {}", param);

        // 确定结算月份（默认为上月）
        LocalDate lastMonth = LocalDate.now().minusMonths(1);
        int year = lastMonth.getYear();
        int month = lastMonth.getMonthValue();

        if (param != null && !param.isBlank()) {
            try {
                String[] parts = param.split("-");
                year = Integer.parseInt(parts[0]);
                month = Integer.parseInt(parts[1]);
            } catch (Exception e) {
                XxlJobHelper.log("参数解析失败，使用默认值: {}-{}", year, month);
            }
        }

        final int finalYear = year;
        final int finalMonth = month;
        context.addAttribute("year", year);
        context.addAttribute("month", month);

        // 获取分布式锁
        String lockKey = JobConstants.LOCK_MONTHLY_SETTLEMENT + ":" + year + "-" + month;
        boolean executed = lockService.executeWithLock(lockKey, JobConstants.DEFAULT_LOCK_TIMEOUT_SECONDS, () -> {
            try {
                XxlJobHelper.log("获取锁成功，开始执行月结算: {}-{}", finalYear, finalMonth);

                Result<SettlementResult> result = billingClient.executeMonthlySettlement(finalYear, finalMonth);

                if (result.isSuccess() && result.getData() != null) {
                    SettlementResult settlement = result.getData();
                    String message = String.format("月结算完成: %d年%d月, 租户数=%d, 账单数=%d, 总金额=%s",
                            finalYear, finalMonth, settlement.getProcessedTenants(),
                            settlement.getGeneratedBills(), settlement.getTotalAmount());
                    context.markSuccess(message);
                    XxlJobHelper.log(message);
                } else {
                    String errorMsg = "月结算失败: " + (result.getMessage() != null ? result.getMessage() : "未知错误");
                    context.markFailure(errorMsg);
                    XxlJobHelper.log(errorMsg);
                    XxlJobHelper.handleFail(errorMsg);
                }
            } catch (Exception e) {
                String errorMsg = "月结算异常: " + e.getMessage();
                context.markFailure(errorMsg);
                log.error("月结算任务执行异常", e);
                XxlJobHelper.log(errorMsg);
                XxlJobHelper.handleFail(errorMsg);
            }
        });

        if (!executed) {
            String skipMsg = String.format("月结算任务跳过执行（锁被其他实例持有）: %d-%d", year, month);
            context.markSuccess(skipMsg);
            XxlJobHelper.log(skipMsg);
        }

        log.info("月结算任务执行完成: {}", context);
    }

    /**
     * 配额重置任务
     * <p>
     * 重置所有租户的周期性配额（月度配额）。
     *
     * @param param 任务参数（未使用）
     */
    @XxlJob(JobConstants.JOB_QUOTA_RESET)
    public void resetPeriodQuota(String param) {
        JobExecutionContext context = JobExecutionContext.create(JobConstants.JOB_QUOTA_RESET, param);
        XxlJobHelper.log("开始执行配额重置任务");

        // 获取分布式锁
        String lockKey = JobConstants.LOCK_QUOTA_RESET + ":" + LocalDate.now().withDayOfMonth(1);
        boolean executed = lockService.executeWithLock(lockKey, JobConstants.DEFAULT_LOCK_TIMEOUT_SECONDS, () -> {
            try {
                XxlJobHelper.log("获取锁成功，开始执行配额重置");

                Result<Integer> result = billingClient.resetPeriodQuota();

                if (result.isSuccess() && result.getData() != null) {
                    int resetCount = result.getData();
                    context.addAttribute("resetCount", resetCount);

                    String message = String.format("配额重置完成: 重置租户数=%d", resetCount);
                    context.markSuccess(message);
                    XxlJobHelper.log(message);
                } else {
                    String errorMsg = "配额重置失败: " + (result.getMessage() != null ? result.getMessage() : "未知错误");
                    context.markFailure(errorMsg);
                    XxlJobHelper.log(errorMsg);
                    XxlJobHelper.handleFail(errorMsg);
                }
            } catch (Exception e) {
                String errorMsg = "配额重置异常: " + e.getMessage();
                context.markFailure(errorMsg);
                log.error("配额重置任务执行异常", e);
                XxlJobHelper.log(errorMsg);
                XxlJobHelper.handleFail(errorMsg);
            }
        });

        if (!executed) {
            String skipMsg = "配额重置任务跳过执行（锁被其他实例持有）";
            context.markSuccess(skipMsg);
            XxlJobHelper.log(skipMsg);
        }

        log.info("配额重置任务执行完成: {}", context);
    }

    /**
     * 解析日期参数
     */
    private LocalDate parseDate(String param, LocalDate defaultDate) {
        if (param == null || param.isBlank()) {
            return defaultDate;
        }
        try {
            return LocalDate.parse(param);
        } catch (Exception e) {
            log.warn("日期参数解析失败: {}, 使用默认值: {}", param, defaultDate);
            return defaultDate;
        }
    }
}
