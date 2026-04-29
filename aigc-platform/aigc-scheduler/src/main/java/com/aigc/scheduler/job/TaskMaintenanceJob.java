package com.aigc.scheduler.job;

import com.aigc.base.result.Result;
import com.aigc.scheduler.client.TaskClient;
import com.aigc.scheduler.constant.JobConstants;
import com.aigc.scheduler.dto.JobExecutionContext;
import com.aigc.scheduler.service.DistributedLockService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 任务维护定时任务
 * <p>
 * 负责执行任务维护相关的定时任务：
 * <ul>
 *     <li>超时扫描：定期扫描处于PROCESSING状态超时的任务，标记为TIMEOUT</li>
 *     <li>僵尸清理：清理长时间处于PENDING状态的僵尸任务</li>
 *     <li>历史归档：将已完成的历史任务归档到历史表</li>
 * </ul>
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TaskMaintenanceJob {

    private final TaskClient taskClient;
    private final DistributedLockService lockService;

    @Value("${job.task.timeout-threshold:30}")
    private int timeoutThresholdMinutes;

    @Value("${job.task.archive-retention-days:90}")
    private int archiveRetentionDays;

    /**
     * 超时任务扫描
     * <p>
     * 扫描处于PROCESSING状态超过阈值时间的任务，将其标记为TIMEOUT。
     *
     * @param param 任务参数（可选，指定超时阈值分钟数）
     */
    @XxlJob(JobConstants.JOB_TIMEOUT_SCAN)
    public void scanTimeoutTasks(String param) {
        JobExecutionContext context = JobExecutionContext.create(JobConstants.JOB_TIMEOUT_SCAN, param);
        XxlJobHelper.log("开始执行超时任务扫描");

        // 解析超时阈值
        int threshold = parseIntParam(param, timeoutThresholdMinutes);
        context.addAttribute("timeoutThreshold", threshold);

        // 获取分布式锁
        boolean executed = lockService.executeWithLock(JobConstants.LOCK_TIMEOUT_SCAN, () -> {
            try {
                XxlJobHelper.log("获取锁成功，开始扫描超时任务，阈值: {}分钟", threshold);

                // 1. 扫描超时任务
                Result<List<String>> scanResult = taskClient.scanTimeoutTasks(threshold);
                if (!scanResult.isSuccess() || scanResult.getData() == null) {
                    String errorMsg = "扫描超时任务失败: " + scanResult.getMessage();
                    context.markFailure(errorMsg);
                    XxlJobHelper.log(errorMsg);
                    XxlJobHelper.handleFail(errorMsg);
                    return;
                }

                List<String> timeoutTaskIds = scanResult.getData();
                context.addAttribute("scannedCount", timeoutTaskIds.size());
                XxlJobHelper.log("扫描到超时任务数量: {}", timeoutTaskIds.size());

                if (timeoutTaskIds.isEmpty()) {
                    context.markSuccess("无超时任务需要处理");
                    XxlJobHelper.log("无超时任务需要处理");
                    return;
                }

                // 2. 批量标记超时
                Result<Integer> markResult = taskClient.markTasksTimeout(timeoutTaskIds);
                if (markResult.isSuccess() && markResult.getData() != null) {
                    int markedCount = markResult.getData();
                    context.addAttribute("markedCount", markedCount);

                    String message = String.format("超时任务扫描完成: 扫描=%d, 标记=%d", timeoutTaskIds.size(), markedCount);
                    context.markSuccess(message);
                    XxlJobHelper.log(message);
                } else {
                    String errorMsg = "标记超时任务失败: " + markResult.getMessage();
                    context.markFailure(errorMsg);
                    XxlJobHelper.log(errorMsg);
                    XxlJobHelper.handleFail(errorMsg);
                }
            } catch (Exception e) {
                String errorMsg = "超时任务扫描异常: " + e.getMessage();
                context.markFailure(errorMsg);
                log.error("超时任务扫描执行异常", e);
                XxlJobHelper.log(errorMsg);
                XxlJobHelper.handleFail(errorMsg);
            }
        });

        if (!executed) {
            String skipMsg = "超时任务扫描跳过执行（锁被其他实例持有）";
            context.markSuccess(skipMsg);
            XxlJobHelper.log(skipMsg);
        }

        log.info("超时任务扫描执行完成: {}", context);
    }

    /**
     * 僵尸任务清理
     * <p>
     * 清理长时间处于PENDING状态的僵尸任务，将其标记为FAILED。
     *
     * @param param 任务参数（可选，指定僵尸阈值小时数）
     */
    @XxlJob(JobConstants.JOB_ZOMBIE_CLEAN)
    public void cleanZombieTasks(String param) {
        JobExecutionContext context = JobExecutionContext.create(JobConstants.JOB_ZOMBIE_CLEAN, param);
        XxlJobHelper.log("开始执行僵尸任务清理");

        // 解析僵尸阈值
        int threshold = parseIntParam(param, JobConstants.DEFAULT_ZOMBIE_THRESHOLD_HOURS);
        context.addAttribute("zombieThreshold", threshold);

        // 获取分布式锁
        boolean executed = lockService.executeWithLock(JobConstants.LOCK_ZOMBIE_CLEAN, () -> {
            try {
                XxlJobHelper.log("获取锁成功，开始清理僵尸任务，阈值: {}小时", threshold);

                // 1. 扫描僵尸任务
                Result<List<String>> scanResult = taskClient.scanZombieTasks(threshold);
                if (!scanResult.isSuccess() || scanResult.getData() == null) {
                    String errorMsg = "扫描僵尸任务失败: " + scanResult.getMessage();
                    context.markFailure(errorMsg);
                    XxlJobHelper.log(errorMsg);
                    XxlJobHelper.handleFail(errorMsg);
                    return;
                }

                List<String> zombieTaskIds = scanResult.getData();
                context.addAttribute("scannedCount", zombieTaskIds.size());
                XxlJobHelper.log("扫描到僵尸任务数量: {}", zombieTaskIds.size());

                if (zombieTaskIds.isEmpty()) {
                    context.markSuccess("无僵尸任务需要清理");
                    XxlJobHelper.log("无僵尸任务需要清理");
                    return;
                }

                // 2. 批量清理
                Result<Integer> cleanResult = taskClient.cleanZombieTasks(zombieTaskIds);
                if (cleanResult.isSuccess() && cleanResult.getData() != null) {
                    int cleanedCount = cleanResult.getData();
                    context.addAttribute("cleanedCount", cleanedCount);

                    String message = String.format("僵尸任务清理完成: 扫描=%d, 清理=%d", zombieTaskIds.size(), cleanedCount);
                    context.markSuccess(message);
                    XxlJobHelper.log(message);
                } else {
                    String errorMsg = "清理僵尸任务失败: " + cleanResult.getMessage();
                    context.markFailure(errorMsg);
                    XxlJobHelper.log(errorMsg);
                    XxlJobHelper.handleFail(errorMsg);
                }
            } catch (Exception e) {
                String errorMsg = "僵尸任务清理异常: " + e.getMessage();
                context.markFailure(errorMsg);
                log.error("僵尸任务清理执行异常", e);
                XxlJobHelper.log(errorMsg);
                XxlJobHelper.handleFail(errorMsg);
            }
        });

        if (!executed) {
            String skipMsg = "僵尸任务清理跳过执行（锁被其他实例持有）";
            context.markSuccess(skipMsg);
            XxlJobHelper.log(skipMsg);
        }

        log.info("僵尸任务清理执行完成: {}", context);
    }

    /**
     * 历史数据归档
     * <p>
     * 将指定天数之前的已完成任务归档到历史表。
     *
     * @param param 任务参数（可选，指定保留天数）
     */
    @XxlJob(JobConstants.JOB_ARCHIVE_HISTORY)
    public void archiveHistoryData(String param) {
        JobExecutionContext context = JobExecutionContext.create(JobConstants.JOB_ARCHIVE_HISTORY, param);
        XxlJobHelper.log("开始执行历史数据归档");

        // 解析保留天数
        int retentionDays = parseIntParam(param, archiveRetentionDays);
        LocalDateTime beforeDate = LocalDateTime.now().minusDays(retentionDays);
        context.addAttribute("retentionDays", retentionDays);
        context.addAttribute("beforeDate", beforeDate);

        // 获取分布式锁（归档任务可能耗时较长，使用更长的锁超时时间）
        boolean executed = lockService.executeWithLock(JobConstants.LOCK_ARCHIVE, 600, () -> {
            try {
                XxlJobHelper.log("获取锁成功，开始归档历史数据，截止日期: {}", beforeDate);

                Result<Integer> result = taskClient.archiveHistoryTasks(beforeDate);

                if (result.isSuccess() && result.getData() != null) {
                    int archivedCount = result.getData();
                    context.addAttribute("archivedCount", archivedCount);

                    String message = String.format("历史数据归档完成: 保留天数=%d, 归档数量=%d", retentionDays, archivedCount);
                    context.markSuccess(message);
                    XxlJobHelper.log(message);
                } else {
                    String errorMsg = "历史数据归档失败: " + (result.getMessage() != null ? result.getMessage() : "未知错误");
                    context.markFailure(errorMsg);
                    XxlJobHelper.log(errorMsg);
                    XxlJobHelper.handleFail(errorMsg);
                }
            } catch (Exception e) {
                String errorMsg = "历史数据归档异常: " + e.getMessage();
                context.markFailure(errorMsg);
                log.error("历史数据归档执行异常", e);
                XxlJobHelper.log(errorMsg);
                XxlJobHelper.handleFail(errorMsg);
            }
        });

        if (!executed) {
            String skipMsg = "历史数据归档跳过执行（锁被其他实例持有）";
            context.markSuccess(skipMsg);
            XxlJobHelper.log(skipMsg);
        }

        log.info("历史数据归档执行完成: {}", context);
    }

    /**
     * 解析整数参数
     */
    private int parseIntParam(String param, int defaultValue) {
        if (param == null || param.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(param.trim());
        } catch (NumberFormatException e) {
            log.warn("参数解析失败: {}, 使用默认值: {}", param, defaultValue);
            return defaultValue;
        }
    }
}
