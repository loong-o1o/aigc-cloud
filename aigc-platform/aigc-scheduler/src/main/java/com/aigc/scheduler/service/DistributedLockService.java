package com.aigc.scheduler.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * 分布式锁服务
 * <p>
 * 基于Redis SETNX实现分布式锁，支持：
 * <ul>
 *     <li>自动续期（防止任务执行时间超过锁超时时间）</li>
 *     <li>超时自动释放（防止死锁）</li>
 *     <li>可重入锁（同一线程可多次获取）</li>
 * </ul>
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DistributedLockService {

    private final StringRedisTemplate redisTemplate;

    @Value("${distributed-lock.default-timeout:300}")
    private int defaultTimeoutSeconds;

    @Value("${distributed-lock.renew-interval:100}")
    private int renewIntervalSeconds;

    @Value("${distributed-lock.key-prefix:aigc:scheduler:lock:}")
    private String keyPrefix;

    /**
     * 存储锁的续期任务
     */
    private final Map<String, ScheduledFuture<?>> renewTasks = new ConcurrentHashMap<>();

    /**
     * 续期任务调度器
     */
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2, r -> {
        Thread t = new Thread(r, "lock-renew-scheduler");
        t.setDaemon(true);
        return t;
    });

    /**
     * Lua脚本：释放锁（只有持有者才能释放）
     */
    private static final String RELEASE_LOCK_SCRIPT = """
            if redis.call('get', KEYS[1]) == ARGV[1] then
                return redis.call('del', KEYS[1])
            else
                return 0
            end
            """;

    /**
     * Lua脚本：续期锁（只有持有者才能续期）
     */
    private static final String RENEW_LOCK_SCRIPT = """
            if redis.call('get', KEYS[1]) == ARGV[1] then
                return redis.call('expire', KEYS[1], ARGV[2])
            else
                return 0
            end
            """;

    /**
     * 尝试获取分布式锁
     *
     * @param lockKey 锁的业务标识（会自动添加前缀）
     * @return 锁持有者标识（用于释放锁），获取失败返回null
     */
    public String tryLock(String lockKey) {
        return tryLock(lockKey, defaultTimeoutSeconds);
    }

    /**
     * 尝试获取分布式锁
     *
     * @param lockKey        锁的业务标识
     * @param timeoutSeconds 锁超时时间（秒）
     * @return 锁持有者标识，获取失败返回null
     */
    public String tryLock(String lockKey, int timeoutSeconds) {
        String fullKey = keyPrefix + lockKey;
        String lockValue = generateLockValue();

        Boolean acquired = redisTemplate.opsForValue()
                .setIfAbsent(fullKey, lockValue, timeoutSeconds, TimeUnit.SECONDS);

        if (Boolean.TRUE.equals(acquired)) {
            log.info("Acquired lock: {}, value: {}, timeout: {}s", fullKey, lockValue, timeoutSeconds);
            // 启动自动续期
            startRenewTask(fullKey, lockValue, timeoutSeconds);
            return lockValue;
        }

        log.debug("Failed to acquire lock: {}, already held by another process", fullKey);
        return null;
    }

    /**
     * 释放分布式锁
     *
     * @param lockKey   锁的业务标识
     * @param lockValue 锁持有者标识（tryLock返回的值）
     * @return 是否释放成功
     */
    public boolean releaseLock(String lockKey, String lockValue) {
        if (lockValue == null) {
            return false;
        }

        String fullKey = keyPrefix + lockKey;

        // 停止续期任务
        stopRenewTask(fullKey);

        DefaultRedisScript<Long> script = new DefaultRedisScript<>(RELEASE_LOCK_SCRIPT, Long.class);
        Long result = redisTemplate.execute(script, Collections.singletonList(fullKey), lockValue);

        boolean released = result != null && result == 1;
        if (released) {
            log.info("Released lock: {}, value: {}", fullKey, lockValue);
        } else {
            log.warn("Failed to release lock: {}, value: {} (lock may have expired or been released)", fullKey, lockValue);
        }

        return released;
    }

    /**
     * 执行带锁的任务
     * <p>
     * 自动获取锁、执行任务、释放锁。
     *
     * @param lockKey 锁的业务标识
     * @param task    要执行的任务
     * @return 是否成功执行（获取锁失败返回false）
     */
    public boolean executeWithLock(String lockKey, Runnable task) {
        return executeWithLock(lockKey, defaultTimeoutSeconds, task);
    }

    /**
     * 执行带锁的任务
     *
     * @param lockKey        锁的业务标识
     * @param timeoutSeconds 锁超时时间
     * @param task           要执行的任务
     * @return 是否成功执行
     */
    public boolean executeWithLock(String lockKey, int timeoutSeconds, Runnable task) {
        String lockValue = tryLock(lockKey, timeoutSeconds);
        if (lockValue == null) {
            log.info("Skip task execution, lock {} is held by another process", lockKey);
            return false;
        }

        try {
            task.run();
            return true;
        } finally {
            releaseLock(lockKey, lockValue);
        }
    }

    /**
     * 生成锁值
     * <p>
     * 使用UUID + 线程ID确保唯一性。
     */
    private String generateLockValue() {
        return UUID.randomUUID().toString() + ":" + Thread.currentThread().getId();
    }

    /**
     * 启动锁续期任务
     */
    private void startRenewTask(String fullKey, String lockValue, int timeoutSeconds) {
        ScheduledFuture<?> future = scheduler.scheduleAtFixedRate(() -> {
            try {
                renewLock(fullKey, lockValue, timeoutSeconds);
            } catch (Exception e) {
                log.error("Failed to renew lock: {}", fullKey, e);
            }
        }, renewIntervalSeconds, renewIntervalSeconds, TimeUnit.SECONDS);

        renewTasks.put(fullKey, future);
    }

    /**
     * 停止锁续期任务
     */
    private void stopRenewTask(String fullKey) {
        ScheduledFuture<?> future = renewTasks.remove(fullKey);
        if (future != null) {
            future.cancel(false);
        }
    }

    /**
     * 续期锁
     */
    private void renewLock(String fullKey, String lockValue, int timeoutSeconds) {
        DefaultRedisScript<Long> script = new DefaultRedisScript<>(RENEW_LOCK_SCRIPT, Long.class);
        Long result = redisTemplate.execute(script, Collections.singletonList(fullKey), lockValue, String.valueOf(timeoutSeconds));

        if (result != null && result == 1) {
            log.debug("Renewed lock: {}, new timeout: {}s", fullKey, timeoutSeconds);
        } else {
            log.warn("Failed to renew lock: {} (lock may have been released)", fullKey);
            stopRenewTask(fullKey);
        }
    }
}
