package com.aigc.scheduler.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 分布式锁服务单元测试
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class DistributedLockServiceTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private DistributedLockService distributedLockService;

    @BeforeEach
    void setUp() {
        distributedLockService = new DistributedLockService(redisTemplate);
        ReflectionTestUtils.setField(distributedLockService, "defaultTimeoutSeconds", 300);
        ReflectionTestUtils.setField(distributedLockService, "renewIntervalSeconds", 100);
        ReflectionTestUtils.setField(distributedLockService, "keyPrefix", "aigc:scheduler:lock:");

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
    }

    @Test
    @DisplayName("获取锁 - 成功")
    void tryLock_Success() {
        // Given
        String lockKey = "test-lock";
        when(valueOperations.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class)))
                .thenReturn(true);

        // When
        String lockValue = distributedLockService.tryLock(lockKey);

        // Then
        assertNotNull(lockValue);
        verify(valueOperations).setIfAbsent(
                eq("aigc:scheduler:lock:test-lock"),
                anyString(),
                eq(300L),
                eq(TimeUnit.SECONDS)
        );
    }

    @Test
    @DisplayName("获取锁 - 失败（锁已被持有）")
    void tryLock_Failure_AlreadyHeld() {
        // Given
        String lockKey = "test-lock";
        when(valueOperations.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class)))
                .thenReturn(false);

        // When
        String lockValue = distributedLockService.tryLock(lockKey);

        // Then
        assertNull(lockValue);
    }

    @Test
    @DisplayName("获取锁 - 自定义超时时间")
    void tryLock_CustomTimeout() {
        // Given
        String lockKey = "test-lock";
        int customTimeout = 60;
        when(valueOperations.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class)))
                .thenReturn(true);

        // When
        String lockValue = distributedLockService.tryLock(lockKey, customTimeout);

        // Then
        assertNotNull(lockValue);
        verify(valueOperations).setIfAbsent(
                anyString(),
                anyString(),
                eq(60L),
                eq(TimeUnit.SECONDS)
        );
    }

    @Test
    @DisplayName("释放锁 - 成功")
    void releaseLock_Success() {
        // Given
        String lockKey = "test-lock";
        String lockValue = "test-value";
        when(redisTemplate.execute(any(RedisScript.class), anyList(), anyString()))
                .thenReturn(1L);

        // When
        boolean released = distributedLockService.releaseLock(lockKey, lockValue);

        // Then
        assertTrue(released);
    }

    @Test
    @DisplayName("释放锁 - 失败（锁已过期或被其他进程释放）")
    void releaseLock_Failure_NotOwner() {
        // Given
        String lockKey = "test-lock";
        String lockValue = "test-value";
        when(redisTemplate.execute(any(RedisScript.class), anyList(), anyString()))
                .thenReturn(0L);

        // When
        boolean released = distributedLockService.releaseLock(lockKey, lockValue);

        // Then
        assertFalse(released);
    }

    @Test
    @DisplayName("释放锁 - lockValue为null")
    void releaseLock_NullLockValue() {
        // When
        boolean released = distributedLockService.releaseLock("test-lock", null);

        // Then
        assertFalse(released);
        verify(redisTemplate, never()).execute(any(RedisScript.class), anyList(), anyString());
    }

    @Test
    @DisplayName("带锁执行任务 - 成功")
    void executeWithLock_Success() {
        // Given
        String lockKey = "test-lock";
        AtomicBoolean taskExecuted = new AtomicBoolean(false);

        when(valueOperations.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class)))
                .thenReturn(true);
        when(redisTemplate.execute(any(RedisScript.class), anyList(), anyString()))
                .thenReturn(1L);

        // When
        boolean result = distributedLockService.executeWithLock(lockKey, () -> taskExecuted.set(true));

        // Then
        assertTrue(result);
        assertTrue(taskExecuted.get());
    }

    @Test
    @DisplayName("带锁执行任务 - 获取锁失败")
    void executeWithLock_LockAcquisitionFailed() {
        // Given
        String lockKey = "test-lock";
        AtomicBoolean taskExecuted = new AtomicBoolean(false);

        when(valueOperations.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class)))
                .thenReturn(false);

        // When
        boolean result = distributedLockService.executeWithLock(lockKey, () -> taskExecuted.set(true));

        // Then
        assertFalse(result);
        assertFalse(taskExecuted.get());
    }

    @Test
    @DisplayName("带锁执行任务 - 任务抛出异常仍释放锁")
    void executeWithLock_TaskThrowsException_LockReleased() {
        // Given
        String lockKey = "test-lock";

        when(valueOperations.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class)))
                .thenReturn(true);
        when(redisTemplate.execute(any(RedisScript.class), anyList(), anyString()))
                .thenReturn(1L);

        // When & Then
        assertThrows(RuntimeException.class, () ->
                distributedLockService.executeWithLock(lockKey, () -> {
                    throw new RuntimeException("Task failed");
                })
        );

        // 验证锁被释放
        verify(redisTemplate).execute(any(RedisScript.class), anyList(), anyString());
    }
}
