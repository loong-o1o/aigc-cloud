package com.aigc.scheduler.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 任务执行上下文
 * <p>
 * 封装任务执行过程中的上下文信息，用于日志记录和监控。
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class JobExecutionContext {

    /**
     * 任务名称
     */
    private String jobName;

    /**
     * 任务参数
     */
    private String jobParam;

    /**
     * 执行ID（XXL-JOB分配）
     */
    private long jobId;

    /**
     * 分片索引（分片任务使用）
     */
    private int shardIndex;

    /**
     * 分片总数
     */
    private int shardTotal;

    /**
     * 执行开始时间
     */
    private LocalDateTime startTime;

    /**
     * 执行结束时间
     */
    private LocalDateTime endTime;

    /**
     * 执行耗时（毫秒）
     */
    private long durationMs;

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 执行结果消息
     */
    private String resultMessage;

    /**
     * 扩展属性
     */
    @Builder.Default
    private Map<String, Object> attributes = new HashMap<>();

    /**
     * 创建执行上下文
     */
    public static JobExecutionContext create(String jobName, String jobParam) {
        return JobExecutionContext.builder()
                .jobName(jobName)
                .jobParam(jobParam)
                .startTime(LocalDateTime.now())
                .build();
    }

    /**
     * 标记执行成功
     */
    public void markSuccess(String message) {
        this.endTime = LocalDateTime.now();
        this.durationMs = java.time.Duration.between(startTime, endTime).toMillis();
        this.success = true;
        this.resultMessage = message;
    }

    /**
     * 标记执行失败
     */
    public void markFailure(String message) {
        this.endTime = LocalDateTime.now();
        this.durationMs = java.time.Duration.between(startTime, endTime).toMillis();
        this.success = false;
        this.resultMessage = message;
    }

    /**
     * 添加扩展属性
     */
    public void addAttribute(String key, Object value) {
        this.attributes.put(key, value);
    }

    /**
     * 获取扩展属性
     */
    @SuppressWarnings("unchecked")
    public <T> T getAttribute(String key) {
        return (T) this.attributes.get(key);
    }
}
