package com.aigc.scheduler.client;

import com.aigc.base.result.Result;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 任务服务Feign客户端
 * <p>
 * 调用aigc-task服务，执行任务维护相关操作。
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@FeignClient(name = "aigc-task", path = "/internal/task", fallback = TaskClientFallback.class)
public interface TaskClient {

    /**
     * 扫描超时任务
     * <p>
     * 查找处于PROCESSING状态超过指定时间的任务。
     *
     * @param timeoutMinutes 超时阈值（分钟）
     * @return 超时任务ID列表
     */
    @GetMapping("/maintenance/timeout-tasks")
    Result<List<String>> scanTimeoutTasks(@RequestParam("timeoutMinutes") int timeoutMinutes);

    /**
     * 批量标记任务超时
     * <p>
     * 将指定任务标记为TIMEOUT状态。
     *
     * @param taskIds 任务ID列表
     * @return 处理的任务数量
     */
    @PostMapping("/maintenance/mark-timeout")
    Result<Integer> markTasksTimeout(@RequestParam("taskIds") List<String> taskIds);

    /**
     * 扫描僵尸任务
     * <p>
     * 查找状态异常的僵尸任务（如长时间处于PENDING状态）。
     *
     * @param pendingHours PENDING状态超过的小时数
     * @return 僵尸任务ID列表
     */
    @GetMapping("/maintenance/zombie-tasks")
    Result<List<String>> scanZombieTasks(@RequestParam("pendingHours") int pendingHours);

    /**
     * 清理僵尸任务
     * <p>
     * 将僵尸任务标记为FAILED并记录原因。
     *
     * @param taskIds 任务ID列表
     * @return 清理的任务数量
     */
    @PostMapping("/maintenance/clean-zombie")
    Result<Integer> cleanZombieTasks(@RequestParam("taskIds") List<String> taskIds);

    /**
     * 归档历史任务
     * <p>
     * 将指定日期之前的已完成任务归档到历史表。
     *
     * @param beforeDate 归档截止日期
     * @return 归档的任务数量
     */
    @PostMapping("/maintenance/archive")
    Result<Integer> archiveHistoryTasks(@RequestParam("beforeDate") LocalDateTime beforeDate);

    /**
     * 获取任务统计数据
     * <p>
     * 获取指定时间范围内的任务统计信息。
     *
     * @param startTime 开始时间
     * @param endTime   结束时间
     * @return 统计数据
     */
    @GetMapping("/statistics")
    Result<TaskStatistics> getTaskStatistics(
            @RequestParam("startTime") LocalDateTime startTime,
            @RequestParam("endTime") LocalDateTime endTime
    );

    /**
     * 任务统计数据
     */
    record TaskStatistics(
            long totalTasks,
            long successTasks,
            long failedTasks,
            long timeoutTasks,
            double avgProcessingTime
    ) {}
}
