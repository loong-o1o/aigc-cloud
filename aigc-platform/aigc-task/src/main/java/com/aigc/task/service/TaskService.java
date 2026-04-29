package com.aigc.task.service;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.enums.TaskStatus;
import com.aigc.base.exception.TaskException;
import com.aigc.task.domain.TaskImage;
import com.aigc.task.domain.TaskVideo;
import com.aigc.task.domain.TaskAudio;
import com.aigc.task.dto.*;
import com.aigc.task.enums.TaskType;
import com.aigc.task.mapper.TaskAudioMapper;
import com.aigc.task.mapper.TaskImageMapper;
import com.aigc.task.mapper.TaskVideoMapper;
import com.aigc.tools.id.SnowflakeIdGenerator;
import com.aigc.tools.json.JsonUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 任务核心服务
 *
 * <p>职责：
 * <ul>
 *   <li>任务创建（生成 taskId，写 Redis + MySQL，入队 MQ）</li>
 *   <li>任务状态查询（优先 Redis，降级 MySQL）</li>
 *   <li>任务状态更新（Worker 调用）</li>
 *   <li>任务取消</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskService {

    /** Redis Key 前缀 */
    private static final String TASK_KEY_PREFIX = "task:";
    private static final Duration TASK_TTL = Duration.ofHours(24);

    private final SnowflakeIdGenerator idGenerator;
    private final ReactiveStringRedisTemplate redisTemplate;
    private final TaskPublisher taskPublisher;
    private final TaskSseService sseService;
    private final TaskImageMapper taskImageMapper;
    private final TaskVideoMapper taskVideoMapper;
    private final TaskAudioMapper taskAudioMapper;

    /**
     * 创建任务
     *
     * @return 全局唯一 taskId
     */
    public Mono<String> createTask(CreateTaskRequest request) {
        String taskId = idGenerator.nextIdStr();
        long now = Instant.now().toEpochMilli();

        // 1. 写入 Redis（实时状态）
        Map<String, String> taskHash = new HashMap<>();
        taskHash.put("status", TaskStatus.PENDING.name());
        taskHash.put("userId", String.valueOf(request.getUserId()));
        taskHash.put("tenantId", String.valueOf(request.getTenantId()));
        taskHash.put("taskType", request.getTaskType().name());
        taskHash.put("modelId", request.getModelId());
        taskHash.put("createTime", String.valueOf(now));
        taskHash.put("progress", "0");

        String redisKey = TASK_KEY_PREFIX + taskId;

        return redisTemplate.opsForHash()
                .putAll(redisKey, taskHash)
                .then(redisTemplate.expire(redisKey, TASK_TTL))
                .then(Mono.fromRunnable(() -> {
                    // 2. 异步写入 MySQL（持久化备份）
                    persistTask(taskId, request);
                }).subscribeOn(Schedulers.boundedElastic()))
                .then(Mono.fromRunnable(() -> {
                    // 3. 发布到 RabbitMQ
                    TaskMessage message = TaskMessage.builder()
                            .messageId(taskId)
                            .taskId(taskId)
                            .taskType(request.getTaskType())
                            .modelId(request.getModelId())
                            .userId(request.getUserId())
                            .tenantId(request.getTenantId())
                            .traceId(request.getTraceId())
                            .params(request.getParams())
                            .timestamp(now)
                            .build();
                    taskPublisher.publish(message);
                }).subscribeOn(Schedulers.boundedElastic()))
                .thenReturn(taskId)
                .doOnSuccess(id -> log.info("[TaskService] Task created: taskId={}, type={}",
                        id, request.getTaskType()));
    }

    /**
     * 查询任务状态（优先 Redis，降级 MySQL）
     */
    public Mono<TaskStatusResponse> getTaskStatus(String taskId, Long userId) {
        String redisKey = TASK_KEY_PREFIX + taskId;

        return redisTemplate.opsForHash()
                .entries(redisKey)
                .collectMap(e -> e.getKey().toString(), e -> e.getValue().toString())
                .flatMap(hash -> {
                    if (hash.isEmpty()) {
                        // Redis 中不存在，从 MySQL 查询
                        return getTaskStatusFromDb(taskId, userId);
                    }

                    // 校验任务归属
                    String taskUserId = hash.get("userId");
                    if (taskUserId != null && !taskUserId.equals(String.valueOf(userId))) {
                        return Mono.error(new TaskException(ErrorCode.FORBIDDEN, "无权访问该任务", null));
                    }

                    return Mono.just(TaskStatusResponse.builder()
                            .taskId(taskId)
                            .taskType(hash.get("taskType"))
                            .status(hash.get("status"))
                            .progress(parseIntSafe(hash.get("progress"), 0))
                            .fileUrl(hash.get("fileUrl"))
                            .errorMessage(hash.get("errorMessage"))
                            .thirdPartyTaskId(hash.get("thirdPartyTaskId"))
                            .createTime(parseLongSafe(hash.get("createTime"), 0L))
                            .build());
                });
    }

    /**
     * 更新任务状态（Worker 调用）
     */
    public Mono<Void> updateTaskStatus(String taskId, TaskStatus status, TaskResult result) {
        String redisKey = TASK_KEY_PREFIX + taskId;

        Map<String, String> updates = new HashMap<>();
        updates.put("status", status.name());
        if (result != null) {
            if (result.getProgress() != null) updates.put("progress", String.valueOf(result.getProgress()));
            if (result.getFileUrl() != null) updates.put("fileUrl", result.getFileUrl());
            if (result.getErrorMessage() != null) updates.put("errorMessage", result.getErrorMessage());
            if (result.getThirdPartyTaskId() != null) updates.put("thirdPartyTaskId", result.getThirdPartyTaskId());
        }

        return redisTemplate.opsForHash()
                .putAll(redisKey, updates)
                .then(Mono.fromRunnable(() -> {
                    // 异步更新 MySQL
                    updateTaskInDb(taskId, status, result);
                }).subscribeOn(Schedulers.boundedElastic()))
                .then(Mono.fromRunnable(() -> {
                    // 推送 SSE 事件
                    TaskStatusEvent event = TaskStatusEvent.builder()
                            .taskId(taskId)
                            .status(status.name())
                            .progress(result != null ? result.getProgress() : null)
                            .fileUrl(result != null ? result.getFileUrl() : null)
                            .errorMessage(result != null ? result.getErrorMessage() : null)
                            .thirdPartyTaskId(result != null ? result.getThirdPartyTaskId() : null)
                            .timestamp(Instant.now().toEpochMilli())
                            .build();
                    sseService.pushEvent(taskId, event);
                }))
                .then();
    }

    /**
     * 取消任务
     */
    public Mono<Void> cancelTask(String taskId, Long userId) {
        String redisKey = TASK_KEY_PREFIX + taskId;

        return redisTemplate.opsForHash()
                .get(redisKey, "status")
                .flatMap(statusObj -> {
                    String currentStatus = statusObj.toString();

                    // 终态任务不可取消
                    if (TaskStatus.valueOf(currentStatus).isTerminal()) {
                        return Mono.error(new TaskException(ErrorCode.TASK_CANCELLED,
                                "任务已完成，无法取消", null));
                    }

                    return redisTemplate.opsForHash()
                            .put(redisKey, "status", TaskStatus.CANCELLED.name())
                            .then(Mono.fromRunnable(() -> {
                                updateTaskStatusInDb(taskId, TaskStatus.CANCELLED);
                                // 推送取消事件
                                sseService.pushEvent(taskId, TaskStatusEvent.builder()
                                        .taskId(taskId)
                                        .status(TaskStatus.CANCELLED.name())
                                        .timestamp(Instant.now().toEpochMilli())
                                        .build());
                            }).subscribeOn(Schedulers.boundedElastic()))
                            .then();
                })
                .switchIfEmpty(Mono.error(new TaskException(ErrorCode.TASK_NOT_FOUND, "任务不存在", null)));
    }

    /**
     * 检查任务是否已被取消（Worker 在关键步骤前调用）
     */
    public Mono<Boolean> isCancelled(String taskId) {
        return redisTemplate.opsForHash()
                .get(TASK_KEY_PREFIX + taskId, "status")
                .map(status -> TaskStatus.CANCELLED.name().equals(status.toString()))
                .defaultIfEmpty(false);
    }

    // ==================== 私有方法 ====================

    private void persistTask(String taskId, CreateTaskRequest request) {
        try {
            switch (request.getTaskType()) {
                case IMAGE -> {
                    TaskImage task = new TaskImage();
                    task.setTaskId(taskId);
                    task.setUserId(request.getUserId());
                    task.setTenantId(request.getTenantId());
                    task.setStatus(TaskStatus.PENDING.name());
                    task.setModelId(request.getModelId());
                    task.setTraceId(request.getTraceId());
                    Map<String, Object> p = request.getParams();
                    if (p != null) {
                        task.setPrompt((String) p.get("prompt"));
                        task.setNegativePrompt((String) p.get("negativePrompt"));
                        task.setWidth(p.get("width") != null ? ((Number) p.get("width")).intValue() : 1024);
                        task.setHeight(p.get("height") != null ? ((Number) p.get("height")).intValue() : 1024);
                        task.setN(p.get("n") != null ? ((Number) p.get("n")).intValue() : 1);
                        task.setStyle((String) p.get("style"));
                    }
                    taskImageMapper.insert(task);
                }
                case VIDEO -> {
                    TaskVideo task = new TaskVideo();
                    task.setTaskId(taskId);
                    task.setUserId(request.getUserId());
                    task.setTenantId(request.getTenantId());
                    task.setStatus(TaskStatus.PENDING.name());
                    task.setModelId(request.getModelId());
                    task.setTraceId(request.getTraceId());
                    Map<String, Object> p = request.getParams();
                    if (p != null) {
                        task.setPrompt((String) p.get("prompt"));
                        task.setDurationSeconds(p.get("durationSeconds") != null
                                ? ((Number) p.get("durationSeconds")).intValue() : 5);
                        task.setResolution((String) p.getOrDefault("resolution", "1280x720"));
                    }
                    taskVideoMapper.insert(task);
                }
                case AUDIO -> {
                    TaskAudio task = new TaskAudio();
                    task.setTaskId(taskId);
                    task.setUserId(request.getUserId());
                    task.setTenantId(request.getTenantId());
                    task.setStatus(TaskStatus.PENDING.name());
                    task.setModelId(request.getModelId());
                    task.setTraceId(request.getTraceId());
                    Map<String, Object> p = request.getParams();
                    if (p != null) {
                        task.setText((String) p.get("text"));
                        task.setVoiceId((String) p.get("voiceId"));
                        task.setFormat((String) p.getOrDefault("format", "mp3"));
                    }
                    taskAudioMapper.insert(task);
                }
            }
        } catch (Exception e) {
            log.error("[TaskService] Failed to persist task to MySQL: taskId={}", taskId, e);
        }
    }

    private void updateTaskInDb(String taskId, TaskStatus status, TaskResult result) {
        try {
            // 尝试更新各分表（只有一个会命中）
            updateImageTask(taskId, status, result);
            updateVideoTask(taskId, status, result);
            updateAudioTask(taskId, status, result);
        } catch (Exception e) {
            log.error("[TaskService] Failed to update task in MySQL: taskId={}", taskId, e);
        }
    }

    private void updateImageTask(String taskId, TaskStatus status, TaskResult result) {
        LambdaUpdateWrapper<TaskImage> wrapper = new LambdaUpdateWrapper<TaskImage>()
                .eq(TaskImage::getTaskId, taskId)
                .set(TaskImage::getStatus, status.name());
        if (result != null) {
            if (result.getFileUrl() != null) wrapper.set(TaskImage::getFileUrl, result.getFileUrl());
            if (result.getThirdPartyTaskId() != null) wrapper.set(TaskImage::getThirdPartyTaskId, result.getThirdPartyTaskId());
            if (result.getErrorMessage() != null) wrapper.set(TaskImage::getErrorMessage, result.getErrorMessage());
            if (result.getRawError() != null) wrapper.set(TaskImage::getRawError, result.getRawError());
            if (status.isTerminal()) wrapper.set(TaskImage::getFinishTime, LocalDateTime.now());
        }
        taskImageMapper.update(null, wrapper);
    }

    private void updateVideoTask(String taskId, TaskStatus status, TaskResult result) {
        LambdaUpdateWrapper<TaskVideo> wrapper = new LambdaUpdateWrapper<TaskVideo>()
                .eq(TaskVideo::getTaskId, taskId)
                .set(TaskVideo::getStatus, status.name());
        if (result != null) {
            if (result.getFileUrl() != null) wrapper.set(TaskVideo::getFileUrl, result.getFileUrl());
            if (result.getThirdPartyTaskId() != null) wrapper.set(TaskVideo::getThirdPartyTaskId, result.getThirdPartyTaskId());
            if (result.getErrorMessage() != null) wrapper.set(TaskVideo::getErrorMessage, result.getErrorMessage());
            if (result.getRawError() != null) wrapper.set(TaskVideo::getRawError, result.getRawError());
            if (status.isTerminal()) wrapper.set(TaskVideo::getFinishTime, LocalDateTime.now());
        }
        taskVideoMapper.update(null, wrapper);
    }

    private void updateAudioTask(String taskId, TaskStatus status, TaskResult result) {
        LambdaUpdateWrapper<TaskAudio> wrapper = new LambdaUpdateWrapper<TaskAudio>()
                .eq(TaskAudio::getTaskId, taskId)
                .set(TaskAudio::getStatus, status.name());
        if (result != null) {
            if (result.getFileUrl() != null) wrapper.set(TaskAudio::getFileUrl, result.getFileUrl());
            if (result.getThirdPartyTaskId() != null) wrapper.set(TaskAudio::getThirdPartyTaskId, result.getThirdPartyTaskId());
            if (result.getErrorMessage() != null) wrapper.set(TaskAudio::getErrorMessage, result.getErrorMessage());
            if (result.getRawError() != null) wrapper.set(TaskAudio::getRawError, result.getRawError());
            if (status.isTerminal()) wrapper.set(TaskAudio::getFinishTime, LocalDateTime.now());
        }
        taskAudioMapper.update(null, wrapper);
    }

    private void updateTaskStatusInDb(String taskId, TaskStatus status) {
        updateTaskInDb(taskId, status, null);
    }

    private Mono<TaskStatusResponse> getTaskStatusFromDb(String taskId, Long userId) {
        // 尝试从各分表查询
        TaskImage imageTask = taskImageMapper.selectOne(
                new LambdaQueryWrapper<TaskImage>().eq(TaskImage::getTaskId, taskId));
        if (imageTask != null) {
            if (!imageTask.getUserId().equals(userId)) {
                return Mono.error(new TaskException(ErrorCode.FORBIDDEN, "无权访问该任务", null));
            }
            return Mono.just(TaskStatusResponse.builder()
                    .taskId(taskId)
                    .taskType(TaskType.IMAGE.name())
                    .status(imageTask.getStatus())
                    .fileUrl(imageTask.getFileUrl())
                    .errorMessage(imageTask.getErrorMessage())
                    .thirdPartyTaskId(imageTask.getThirdPartyTaskId())
                    .build());
        }
        return Mono.error(new TaskException(ErrorCode.TASK_NOT_FOUND, "任务不存在", null));
    }

    private int parseIntSafe(String value, int defaultValue) {
        if (value == null) return defaultValue;
        try { return Integer.parseInt(value); } catch (NumberFormatException e) { return defaultValue; }
    }

    private long parseLongSafe(String value, long defaultValue) {
        if (value == null) return defaultValue;
        try { return Long.parseLong(value); } catch (NumberFormatException e) { return defaultValue; }
    }

    /**
     * 任务处理结果（Worker 回调时使用）
     */
    @lombok.Data
    @lombok.Builder
    @lombok.NoArgsConstructor
    @lombok.AllArgsConstructor
    public static class TaskResult {
        private Integer progress;
        private String fileUrl;
        private String errorMessage;
        private String rawError;
        private String thirdPartyTaskId;
    }
}
