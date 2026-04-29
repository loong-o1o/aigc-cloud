package com.aigc.tools.id;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("SnowflakeIdGenerator 雪花算法ID生成器测试")
class SnowflakeIdGeneratorTest {

    private SnowflakeIdGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new SnowflakeIdGenerator(1L, 1L);
    }

    @Test
    @DisplayName("生成的ID为正数")
    void generatedIdIsPositive() {
        long id = generator.nextId();
        assertThat(id).isPositive();
    }

    @Test
    @DisplayName("连续生成的ID单调递增")
    void generatedIdsAreMonotonicallyIncreasing() {
        long id1 = generator.nextId();
        long id2 = generator.nextId();
        long id3 = generator.nextId();
        assertThat(id1).isLessThan(id2);
        assertThat(id2).isLessThan(id3);
    }

    @Test
    @DisplayName("单线程生成1000个ID无重复")
    void noduplicatesInSingleThread() {
        Set<Long> ids = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            ids.add(generator.nextId());
        }
        assertThat(ids).hasSize(1000);
    }

    @Test
    @DisplayName("多线程并发生成ID无重复")
    void noduplicatesInMultiThread() throws InterruptedException {
        int threadCount = 10;
        int idsPerThread = 100;
        Set<Long> ids = ConcurrentHashMap.newKeySet();
        CountDownLatch latch = new CountDownLatch(threadCount);
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    for (int j = 0; j < idsPerThread; j++) {
                        ids.add(generator.nextId());
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();
        assertThat(ids).hasSize(threadCount * idsPerThread);
    }

    @Test
    @DisplayName("短码生成不为空")
    void shortCodeIsNotEmpty() {
        String shortCode = generator.nextShortCode();
        assertThat(shortCode).isNotBlank();
        assertThat(shortCode.length()).isLessThanOrEqualTo(13);
    }
}
