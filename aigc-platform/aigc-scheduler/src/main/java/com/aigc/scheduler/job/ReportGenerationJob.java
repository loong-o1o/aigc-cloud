package com.aigc.scheduler.job;

import com.aigc.base.result.Result;
import com.aigc.scheduler.client.BillingClient;
import com.aigc.scheduler.client.ModelClient;
import com.aigc.scheduler.client.TaskClient;
import com.aigc.scheduler.constant.JobConstants;
import com.aigc.scheduler.dto.JobExecutionContext;
import com.aigc.scheduler.service.DistributedLockService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.HashMap;
import java.util.Map;

/**
 * 报表生成定时任务
 * <p>
 * 负责生成各类统计报表：
 * <ul>
 *     <li>日报：每天凌晨6点生成前一天的统计报表</li>
 *     <li>周报：每周一凌晨7点生成上周的统计报表</li>
 * </ul>
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReportGenerationJob {

    private final TaskClient taskClient;
    private final ModelClient modelClient;
    private final BillingClient billingClient;
    private final DistributedLockService lockService;

    /**
     * 生成日报
     * <p>
     * 汇总前一天的任务执行、模型调用、计费等数据，生成日报。
     *
     * @param param 任务参数（可选，指定报表日期，格式：yyyy-MM-dd）
     */
    @XxlJob(JobConstants.JOB_DAILY_REPORT)
    public void generateDailyReport(String param) {
        JobExecutionContext context = JobExecutionContext.create(JobConstants.JOB_DAILY_REPORT, param);
        XxlJobHelper.log("开始生成日报");

        // 确定报表日期（默认为昨天）
        LocalDate reportDate = parseDate(param, LocalDate.now().minusDays(1));
        context.addAttribute("reportDate", reportDate);

        // 获取分布式锁
        String lockKey = JobConstants.LOCK_DAILY_REPORT + ":" + reportDate;
        boolean executed = lockService.executeWithLock(lockKey, () -> {
            try {
                XxlJobHelper.log("获取锁成功，开始生成日报: {}", reportDate);

                Map<String, Object> reportData = new HashMap<>();
                reportData.put("reportDate", reportDate);
                reportData.put("reportType", "DAILY");
                reportData.put("generatedAt", LocalDateTime.now());

                // 1. 获取任务统计
                LocalDateTime startTime = reportDate.atStartOfDay();
                LocalDateTime endTime = reportDate.plusDays(1).atStartOfDay();

                try {
                    Result<TaskClient.TaskStatistics> taskStats = taskClient.getTaskStatistics(startTime, endTime);
                    if (taskStats.isSuccess() && taskStats.getData() != null) {
                        TaskClient.TaskStatistics stats = taskStats.getData();
                        reportData.put("taskTotal", stats.totalTasks());
                        reportData.put("taskSuccess", stats.successTasks());
                        reportData.put("taskFailed", stats.failedTasks());
                        reportData.put("taskTimeout", stats.timeoutTasks());
                        reportData.put("taskAvgProcessingTime", stats.avgProcessingTime());
                        XxlJobHelper.log("任务统计: 总数={}, 成功={}, 失败={}, 超时={}",
                                stats.totalTasks(), stats.successTasks(), stats.failedTasks(), stats.timeoutTasks());
                    }
                } catch (Exception e) {
                    XxlJobHelper.log("获取任务统计失败: {}", e.getMessage());
                    log.warn("获取任务统计失败", e);
                }

                // 2. 获取模型调用统计（汇总所有模型）
                try {
                    Result<java.util.List<String>> modelsResult = modelClient.listEnabledModels();
                    if (modelsResult.isSuccess() && modelsResult.getData() != null) {
                        long totalCalls = 0;
                        long totalSuccess = 0;
                        long totalFailed = 0;

                        for (String modelId : modelsResult.getData()) {
                            try {
                                Result<ModelClient.ModelStatistics> modelStats = modelClient.getModelStatistics(modelId);
                                if (modelStats.isSuccess() && modelStats.getData() != null) {
                                    ModelClient.ModelStatistics stats = modelStats.getData();
                                    totalCalls += stats.totalCalls();
                                    totalSuccess += stats.successCalls();
                                    totalFailed += stats.failedCalls();
                                }
                            } catch (Exception e) {
                                log.warn("获取模型 {} 统计失败", modelId, e);
                            }
                        }

                        reportData.put("modelTotalCalls", totalCalls);
                        reportData.put("modelSuccessCalls", totalSuccess);
                        reportData.put("modelFailedCalls", totalFailed);
                        XxlJobHelper.log("模型调用统计: 总调用={}, 成功={}, 失败={}", totalCalls, totalSuccess, totalFailed);
                    }
                } catch (Exception e) {
                    XxlJobHelper.log("获取模型统计失败: {}", e.getMessage());
                    log.warn("获取模型统计失败", e);
                }

                // 3. 获取计费统计
                try {
                    Result<java.util.List<Long>> tenantsResult = billingClient.getPendingSettlementTenants(reportDate);
                    if (tenantsResult.isSuccess() && tenantsResult.getData() != null) {
                        reportData.put("activeTenants", tenantsResult.getData().size());
                        XxlJobHelper.log("活跃租户数: {}", tenantsResult.getData().size());
                    }
                } catch (Exception e) {
                    XxlJobHelper.log("获取计费统计失败: {}", e.getMessage());
                    log.warn("获取计费统计失败", e);
                }

                // TODO: 将报表数据持久化到数据库或发送通知
                // 这里仅记录日志，实际应用中应保存到报表表或发送邮件/消息通知

                context.addAttribute("reportData", reportData);
                String message = String.format("日报生成完成: 日期=%s, 任务数=%s, 模型调用=%s",
                        reportDate,
                        reportData.getOrDefault("taskTotal", "N/A"),
                        reportData.getOrDefault("modelTotalCalls", "N/A"));
                context.markSuccess(message);
                XxlJobHelper.log(message);
                XxlJobHelper.log("报表数据: {}", reportData);

            } catch (Exception e) {
                String errorMsg = "日报生成异常: " + e.getMessage();
                context.markFailure(errorMsg);
                log.error("日报生成执行异常", e);
                XxlJobHelper.log(errorMsg);
                XxlJobHelper.handleFail(errorMsg);
            }
        });

        if (!executed) {
            String skipMsg = "日报生成跳过执行（锁被其他实例持有）: " + reportDate;
            context.markSuccess(skipMsg);
            XxlJobHelper.log(skipMsg);
        }

        log.info("日报生成执行完成: {}", context);
    }

    /**
     * 生成周报
     * <p>
     * 汇总上周的任务执行、模型调用、计费等数据，生成周报。
     *
     * @param param 任务参数（可选，指定周报结束日期，格式：yyyy-MM-dd）
     */
    @XxlJob(JobConstants.JOB_WEEKLY_REPORT)
    public void generateWeeklyReport(String param) {
        JobExecutionContext context = JobExecutionContext.create(JobConstants.JOB_WEEKLY_REPORT, param);
        XxlJobHelper.log("开始生成周报");

        // 确定报表周期（默认为上周一到上周日）
        LocalDate endDate = parseDate(param, LocalDate.now().minusDays(1));
        LocalDate startDate = endDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        if (param == null || param.isBlank()) {
            // 默认取上周
            startDate = LocalDate.now().minusWeeks(1).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            endDate = startDate.plusDays(6);
        }

        context.addAttribute("startDate", startDate);
        context.addAttribute("endDate", endDate);

        final LocalDate finalStartDate = startDate;
        final LocalDate finalEndDate = endDate;

        // 获取分布式锁
        String lockKey = JobConstants.LOCK_WEEKLY_REPORT + ":" + startDate;
        boolean executed = lockService.executeWithLock(lockKey, () -> {
            try {
                XxlJobHelper.log("获取锁成功，开始生成周报: {} ~ {}", finalStartDate, finalEndDate);

                Map<String, Object> reportData = new HashMap<>();
                reportData.put("startDate", finalStartDate);
                reportData.put("endDate", finalEndDate);
                reportData.put("reportType", "WEEKLY");
                reportData.put("generatedAt", LocalDateTime.now());

                // 1. 获取任务统计
                LocalDateTime startTime = finalStartDate.atStartOfDay();
                LocalDateTime endTime = finalEndDate.plusDays(1).atStartOfDay();

                try {
                    Result<TaskClient.TaskStatistics> taskStats = taskClient.getTaskStatistics(startTime, endTime);
                    if (taskStats.isSuccess() && taskStats.getData() != null) {
                        TaskClient.TaskStatistics stats = taskStats.getData();
                        reportData.put("taskTotal", stats.totalTasks());
                        reportData.put("taskSuccess", stats.successTasks());
                        reportData.put("taskFailed", stats.failedTasks());
                        reportData.put("taskTimeout", stats.timeoutTasks());
                        reportData.put("taskAvgProcessingTime", stats.avgProcessingTime());

                        // 计算成功率
                        double successRate = stats.totalTasks() > 0
                                ? (double) stats.successTasks() / stats.totalTasks() * 100
                                : 0;
                        reportData.put("taskSuccessRate", String.format("%.2f%%", successRate));

                        XxlJobHelper.log("周任务统计: 总数={}, 成功率={}%", stats.totalTasks(), String.format("%.2f", successRate));
                    }
                } catch (Exception e) {
                    XxlJobHelper.log("获取任务统计失败: {}", e.getMessage());
                    log.warn("获取任务统计失败", e);
                }

                // 2. 获取模型调用统计
                try {
                    Result<java.util.List<String>> modelsResult = modelClient.listEnabledModels();
                    if (modelsResult.isSuccess() && modelsResult.getData() != null) {
                        long totalCalls = 0;
                        long totalSuccess = 0;

                        for (String modelId : modelsResult.getData()) {
                            try {
                                Result<ModelClient.ModelStatistics> modelStats = modelClient.getModelStatistics(modelId);
                                if (modelStats.isSuccess() && modelStats.getData() != null) {
                                    ModelClient.ModelStatistics stats = modelStats.getData();
                                    totalCalls += stats.totalCalls();
                                    totalSuccess += stats.successCalls();
                                }
                            } catch (Exception e) {
                                log.warn("获取模型 {} 统计失败", modelId, e);
                            }
                        }

                        reportData.put("modelTotalCalls", totalCalls);
                        reportData.put("modelSuccessCalls", totalSuccess);

                        double modelSuccessRate = totalCalls > 0 ? (double) totalSuccess / totalCalls * 100 : 0;
                        reportData.put("modelSuccessRate", String.format("%.2f%%", modelSuccessRate));

                        XxlJobHelper.log("周模型调用统计: 总调用={}, 成功率={}%", totalCalls, String.format("%.2f", modelSuccessRate));
                    }
                } catch (Exception e) {
                    XxlJobHelper.log("获取模型统计失败: {}", e.getMessage());
                    log.warn("获取模型统计失败", e);
                }

                // TODO: 将报表数据持久化到数据库或发送通知

                context.addAttribute("reportData", reportData);
                String message = String.format("周报生成完成: %s ~ %s, 任务数=%s, 模型调用=%s",
                        finalStartDate, finalEndDate,
                        reportData.getOrDefault("taskTotal", "N/A"),
                        reportData.getOrDefault("modelTotalCalls", "N/A"));
                context.markSuccess(message);
                XxlJobHelper.log(message);
                XxlJobHelper.log("报表数据: {}", reportData);

            } catch (Exception e) {
                String errorMsg = "周报生成异常: " + e.getMessage();
                context.markFailure(errorMsg);
                log.error("周报生成执行异常", e);
                XxlJobHelper.log(errorMsg);
                XxlJobHelper.handleFail(errorMsg);
            }
        });

        if (!executed) {
            String skipMsg = String.format("周报生成跳过执行（锁被其他实例持有）: %s ~ %s", startDate, endDate);
            context.markSuccess(skipMsg);
            XxlJobHelper.log(skipMsg);
        }

        log.info("周报生成执行完成: {}", context);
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
