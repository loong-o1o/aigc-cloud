package com.aigc.scheduler.job;

import com.aigc.base.result.Result;
import com.aigc.scheduler.client.TaskClient;
import com.aigc.scheduler.service.DistributedLockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 任务维护任务单元测试
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class TaskMaintenanceJobTest {

    @Mock
    private TaskClient taskClient;

    @Mock
    private DistributedLockService lockService;

    @InjectMocks
    private TaskMaintenanceJob taskMaintenanceJob;

    @BeforeEach
    void setUp() {
        // 设置默认配置值
        ReflectionTestUtils.setField(taskMaintenanceJob, "timeoutThresholdMinutes", 30);
        ReflectionTestUtils.setField(taskMaintenanceJob, "archiveRetentionDays", 90);

        // 默认锁获取成功
        when(lockService.executeWithLock(anyString(), any(Runnable.class)))
                .thenAnswer(invocation -> {
                    Runnable task = invocation.getArgument(1);
                    task.run();
                    return true;
                });

        when(lockService.executeWithLock(anyString(), anyInt(), any(Runnable.class)))
                .thenAnswer(invocation -> {
                    Runnable task = invocation.getArgument(2);
                    task.run();
                    return true;
                });
    }

    @Test
    @DisplayName("超时扫描 - 发现并标记超时任务")
    void scanTimeoutTasks_FoundAndMarked() {
        // Given
        List<String> timeoutTaskIds = Arrays.asList("task-001", "task-002", "task-003");
        when(taskClient.scanTimeoutTasks(30)).thenReturn(Result.success(timeoutTaskIds));
        when(taskClient.markTasksTimeout(timeoutTaskIds)).thenReturn(Result.success(3));

        // When
        taskMaintenanceJob.scanTimeoutTasks(null);

        // Then
        verify(taskClient).scanTimeoutTasks(30);
        verify(taskClient).markTasksTimeout(timeoutTaskIds);
    }

    @Test
    @DisplayName("超时扫描 - 无超时任务")
    void scanTimeoutTasks_NoTimeoutTasks() {
        // Given
        when(taskClient.scanTimeoutTasks(30)).thenReturn(Result.success(Collections.emptyList()));

        // When
        taskMaintenanceJob.scanTimeoutTasks(null);

        // Then
        verify(taskClient).scanTimeoutTasks(30);
        verify(taskClient, never()).markTasksTimeout(any());
    }

    @Test
    @DisplayName("超时扫描 - 自定义阈值参数")
    void scanTimeoutTasks_CustomThreshold() {
        // Given
        when(taskClient.scanTimeoutTasks(60)).thenReturn(Result.success(Collections.emptyList()));

        // When
        taskMaintenanceJob.scanTimeoutTasks("60");

        // Then
        verify(taskClient).scanTimeoutTasks(60);
    }

    @Test
    @DisplayName("僵尸清理 - 发现并清理僵尸任务")
    void cleanZombieTasks_FoundAndCleaned() {
        // Given
        List<String> zombieTaskIds = Arrays.asList("zombie-001", "zombie-002");
        when(taskClient.scanZombieTasks(24)).thenReturn(Result.success(zombieTaskIds));
        when(taskClient.cleanZombieTasks(zombieTaskIds)).thenReturn(Result.success(2));

        // When
        taskMaintenanceJob.cleanZombieTasks(null);

        // Then
        verify(taskClient).scanZombieTasks(24);
        verify(taskClient).cleanZombieTasks(zombieTaskIds);
    }

    @Test
    @DisplayName("僵尸清理 - 无僵尸任务")
    void cleanZombieTasks_NoZombieTasks() {
        // Given
        when(taskClient.scanZombieTasks(24)).thenReturn(Result.success(Collections.emptyList()));

        // When
        taskMaintenanceJob.cleanZombieTasks(null);

        // Then
        verify(taskClient).scanZombieTasks(24);
        verify(taskClient, never()).cleanZombieTasks(any());
    }

    @Test
    @DisplayName("历史归档 - 成功归档")
    void archiveHistoryData_Success() {
        // Given
        when(taskClient.archiveHistoryTasks(any(LocalDateTime.class))).thenReturn(Result.success(1000));

        // When
        taskMaintenanceJob.archiveHistoryData(null);

        // Then
        verify(taskClient).archiveHistoryTasks(any(LocalDateTime.class));
    }

    @Test
    @DisplayName("历史归档 - 自定义保留天数")
    void archiveHistoryData_CustomRetentionDays() {
        // Given
        when(taskClient.archiveHistoryTasks(any(LocalDateTime.class))).thenReturn(Result.success(500));

        // When
        taskMaintenanceJob.archiveHistoryData("30");

        // Then
        verify(taskClient).archiveHistoryTasks(any(LocalDateTime.class));
    }

    @Test
    @DisplayName("超时扫描 - 锁被占用时跳过")
    void scanTimeoutTasks_SkipWhenLockHeld() {
        // Given
        when(lockService.executeWithLock(anyString(), any(Runnable.class))).thenReturn(false);

        // When
        taskMaintenanceJob.scanTimeoutTasks(null);

        // Then
        verify(taskClient, never()).scanTimeoutTasks(anyInt());
    }
}
