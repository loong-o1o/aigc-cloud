package com.aigc.scheduler.client;

import com.aigc.base.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * TaskClient 降级实现
 */
@Slf4j
@Component
public class TaskClientFallback implements TaskClient {

    @Override
    public Result<List<String>> scanTimeoutTasks(int timeoutMinutes) {
        log.warn("TaskClient.scanTimeoutTasks 降级, timeoutMinutes={}", timeoutMinutes);
        return Result.success(Collections.emptyList());
    }

    @Override
    public Result<Integer> markTasksTimeout(List<String> taskIds) {
        log.warn("TaskClient.markTasksTimeout 降级, taskIds={}", taskIds);
        return Result.success(0);
    }

    @Override
    public Result<List<String>> scanZombieTasks(int pendingHours) {
        log.warn("TaskClient.scanZombieTasks 降级, pendingHours={}", pendingHours);
        return Result.success(Collections.emptyList());
    }

    @Override
    public Result<Integer> cleanZombieTasks(List<String> taskIds) {
        log.warn("TaskClient.cleanZombieTasks 降级, taskIds={}", taskIds);
        return Result.success(0);
    }

    @Override
    public Result<Integer> archiveHistoryTasks(LocalDateTime beforeDate) {
        log.warn("TaskClient.archiveHistoryTasks 降级, beforeDate={}", beforeDate);
        return Result.success(0);
    }

    @Override
    public Result<TaskStatistics> getTaskStatistics(LocalDateTime startTime, LocalDateTime endTime) {
        log.warn("TaskClient.getTaskStatistics 降级, startTime={}, endTime={}", startTime, endTime);
        return Result.success(null);
    }
}
