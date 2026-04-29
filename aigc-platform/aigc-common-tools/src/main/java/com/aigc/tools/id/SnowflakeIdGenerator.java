package com.aigc.tools.id;

import lombok.extern.slf4j.Slf4j;

/**
 * 雪花算法 ID 生成器
 * <p>
 * 64位ID结构：
 * - 1位符号位（固定0）
 * - 41位时间戳（毫秒，可用约69年）
 * - 10位机器ID（5位数据中心 + 5位机器）
 * - 12位序列号（每毫秒最多4096个ID）
 * <p>
 * 线程安全，单例使用。
 */
@Slf4j
public class SnowflakeIdGenerator {

    // 起始时间戳（2024-01-01 00:00:00 UTC）
    private static final long EPOCH = 1704067200000L;

    private static final long WORKER_ID_BITS = 5L;
    private static final long DATACENTER_ID_BITS = 5L;
    private static final long SEQUENCE_BITS = 12L;

    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);       // 31
    private static final long MAX_DATACENTER_ID = ~(-1L << DATACENTER_ID_BITS); // 31

    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;                          // 12
    private static final long DATACENTER_ID_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;     // 17
    private static final long TIMESTAMP_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS + DATACENTER_ID_BITS; // 22

    private static final long SEQUENCE_MASK = ~(-1L << SEQUENCE_BITS); // 4095

    private final long workerId;
    private final long datacenterId;
    private long sequence = 0L;
    private long lastTimestamp = -1L;

    /**
     * 默认构造（workerId=1, datacenterId=1）
     */
    public SnowflakeIdGenerator() {
        this(1L, 1L);
    }

    public SnowflakeIdGenerator(long workerId, long datacenterId) {
        if (workerId > MAX_WORKER_ID || workerId < 0) {
            throw new IllegalArgumentException("workerId 必须在 0~" + MAX_WORKER_ID + " 之间");
        }
        if (datacenterId > MAX_DATACENTER_ID || datacenterId < 0) {
            throw new IllegalArgumentException("datacenterId 必须在 0~" + MAX_DATACENTER_ID + " 之间");
        }
        this.workerId = workerId;
        this.datacenterId = datacenterId;
    }

    /**
     * 生成下一个 Long 类型 ID
     */
    public synchronized long nextId() {
        long timestamp = currentTime();

        if (timestamp < lastTimestamp) {
            long offset = lastTimestamp - timestamp;
            if (offset <= 5) {
                // 时钟回拨在5ms内，等待追上
                try {
                    Thread.sleep(offset << 1);
                    timestamp = currentTime();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            if (timestamp < lastTimestamp) {
                throw new RuntimeException("时钟回拨异常，拒绝生成ID，回拨时间：" + (lastTimestamp - timestamp) + "ms");
            }
        }

        if (lastTimestamp == timestamp) {
            sequence = (sequence + 1) & SEQUENCE_MASK;
            if (sequence == 0) {
                // 当前毫秒序列号用尽，等待下一毫秒
                timestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            sequence = 0L;
        }

        lastTimestamp = timestamp;

        return ((timestamp - EPOCH) << TIMESTAMP_SHIFT)
                | (datacenterId << DATACENTER_ID_SHIFT)
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    /**
     * 生成 String 类型 ID
     */
    public String nextIdStr() {
        return String.valueOf(nextId());
    }

    /**
     * 生成短码（Base62编码，约11位）
     */
    public String nextShortCode() {
        return Base62.encode(nextId());
    }

    private long waitNextMillis(long lastTimestamp) {
        long timestamp = currentTime();
        while (timestamp <= lastTimestamp) {
            timestamp = currentTime();
        }
        return timestamp;
    }

    private long currentTime() {
        return System.currentTimeMillis();
    }

    /**
     * Base62 编码工具（内部类）
     */
    private static final class Base62 {
        private static final char[] CHARS = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz".toCharArray();

        static String encode(long value) {
            if (value == 0) return "0";
            StringBuilder sb = new StringBuilder();
            while (value > 0) {
                sb.insert(0, CHARS[(int) (value % 62)]);
                value /= 62;
            }
            return sb.toString();
        }
    }
}
