package com.aigc.task.worker;

import com.aigc.base.constants.MqConstants;
import com.aigc.base.enums.TaskStatus;
import com.aigc.task.client.ModelGatewayClient;
import com.aigc.task.dto.TaskMessage;
import com.aigc.task.service.TaskErrorRecorder;
import com.aigc.task.service.TaskService;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;

/**
 * 图像生成任务 Worker
 *
 * <p>处理流程：
 * <ol>
 *   <li>幂等检查（Redis 状态）</li>
 *   <li>更新状态为 PROCESSING</li>
 *   <li>调用 aigc-model 提交图像任务</li>
 *   <li>轮询第三方任务状态（最多5分钟）</li>
 *   <li>成功：更新状态 + 推送 SSE</li>
 *   <li>失败：记录错误 + 推送 SSE</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ImageTaskWorker {

    /** 轮询间隔 */
    private static final Duration POLL_INTERVAL = Duration.ofSeconds(5);
    /** 最大轮询次数（5分钟） */
    private static final int MAX_POLL_COUNT = 60;

    private final TaskService taskService;
    private final ModelGatewayClient modelGatewayClient;
    private final TaskErrorRecorder errorRecorder;

    @RabbitListener(queues = MqConstants.TASK_IMAGE_QUEUE,
            containerFactory = "rabbitListenerContainerFactory")
    public void processImageTask(TaskMessage message, Channel channel,
                                  @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        String taskId = message.getTaskId();
        log.info("[ImageTaskWorker] Processing task: taskId={}", taskId);

        try {
            // 1. 幂等检查：若任务已是终态（被取消/已完成），直接 ACK 跳过
            Boolean cancelled = taskService.isCancelled(taskId).block();
            if (Boolean.TRUE.equals(cancelled)) {
                log.info("[ImageTaskWorker] Task cancelled, skipping: taskId={}", taskId);
                channel.basicAck(deliveryTag, false);
                return;
            }

            // 2. 更新状态为 PROCESSING
            taskService.updateTaskStatus(taskId, TaskStatus.PROCESSING,
                    TaskService.TaskResult.builder().progress(0).build()).block();

            // 3. 构建图像请求并提交
            Map<String, Object> params = message.getParams();
            String thirdPartyTaskId = modelGatewayClient.submitImageTask(
                    message.getModelId(),
                    params,
                    message.getUserId(),
                    message.getTenantId(),
                    message.getTraceId(),
                    taskId
            ).block();

            if (thirdPartyTaskId == null || thirdPartyTaskId.isBlank()) {
                throw new RuntimeException("submitImageTask returned empty thirdPartyTaskId");
            }

            log.info("[ImageTaskWorker] Image task submitted: taskId={}, thirdPartyTaskId={}",
                    taskId, thirdPartyTaskId);

            // 4. 轮询第三方任务状态
            String provider = extractProvider(message.getModelId());
            final String finalThirdPartyTaskId = thirdPartyTaskId;

            String[] finalResult = {null};
            String[] finalError = {null};

            Flux.interval(POLL_INTERVAL)
                    .take(MAX_POLL_COUNT)
                    .flatMap(i -> {
                        // 每次轮询前检查是否被取消
                        Boolean isCancelled = taskService.isCancelled(taskId).block();
                        if (Boolean.TRUE.equals(isCancelled)) {
                            return Flux.error(new TaskCancelledException());
                        }
                        return modelGatewayClient.queryTaskStatus(provider, finalThirdPartyTaskId).flux();
                    })
                    .takeUntil(status -> "SUCCESS".equals(status.getStatus()) || "FAILED".equals(status.getStatus()))
                    .last()
                    .doOnSuccess(status -> {
                        if ("SUCCESS".equals(status.getStatus()) && status.getResultUrls() != null
                                && !status.getResultUrls().isEmpty()) {
                            finalResult[0] = status.getResultUrls().get(0);
                        } else {
                            finalError[0] = status.getFriendlyError() != null
                                    ? status.getFriendlyError() : "图像生成失败，请稍后重试";
                        }
                    })
                    .block(Duration.ofMinutes(6)); // 最大等待6分钟

            // 5. 处理结果
            if (finalResult[0] != null) {
                // 成功
                taskService.updateTaskStatus(taskId, TaskStatus.SUCCESS,
                        TaskService.TaskResult.builder()
                                .progress(100)
                                .fileUrl(finalResult[0])
                                .thirdPartyTaskId(finalThirdPartyTaskId)
                                .build()).block();
                log.info("[ImageTaskWorker] Task succeeded: taskId={}, fileUrl={}", taskId, finalResult[0]);
            } else {
                // 失败
                String errorMsg = finalError[0] != null ? finalError[0] : "图像生成失败，请稍后重试";
                taskService.updateTaskStatus(taskId, TaskStatus.FAILED,
                        TaskService.TaskResult.builder()
                                .errorMessage(errorMsg)
                                .thirdPartyTaskId(finalThirdPartyTaskId)
                                .build()).block();
                log.warn("[ImageTaskWorker] Task failed: taskId={}, error={}", taskId, errorMsg);
            }

            channel.basicAck(deliveryTag, false);

        } catch (TaskCancelledException e) {
            log.info("[ImageTaskWorker] Task was cancelled during processing: taskId={}", taskId);
            try { channel.basicAck(deliveryTag, false); } catch (IOException ex) { /* ignore */ }

        } catch (Exception e) {
            log.error("[ImageTaskWorker] Unexpected error processing task: taskId={}", taskId, e);
            try {
                // 更新为失败状态
                taskService.updateTaskStatus(taskId, TaskStatus.FAILED,
                        TaskService.TaskResult.builder()
                                .errorMessage("图像生成失败，请稍后重试")
                                .rawError(e.getMessage())
                                .build()).block();
                // NACK，不重新入队（避免无限循环），进入死信队列
                channel.basicNack(deliveryTag, false, false);
            } catch (IOException ex) {
                log.error("[ImageTaskWorker] Failed to NACK message", ex);
            }
        }
    }

    private String extractProvider(String modelId) {
        // 根据 modelId 前缀判断厂商（简化实现）
        if (modelId.startsWith("doubao")) return "volcengine";
        if (modelId.startsWith("wanx")) return "aliyun";
        return "openai";
    }

    /** 任务取消异常（内部使用） */
    private static class TaskCancelledException extends RuntimeException {
        TaskCancelledException() { super("Task cancelled"); }
    }
}
