package com.aigc.task.worker;

import com.aigc.base.constants.MqConstants;
import com.aigc.base.enums.TaskStatus;
import com.aigc.task.client.ModelGatewayClient;
import com.aigc.task.dto.TaskMessage;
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
 * 视频生成任务 Worker
 *
 * <p>视频生成耗时更长（最多2小时），轮询间隔10秒，最多720次。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VideoTaskWorker {

    private static final Duration POLL_INTERVAL = Duration.ofSeconds(10);
    private static final int MAX_POLL_COUNT = 720; // 2小时

    private final TaskService taskService;
    private final ModelGatewayClient modelGatewayClient;

    @RabbitListener(queues = MqConstants.TASK_VIDEO_QUEUE,
            containerFactory = "rabbitListenerContainerFactory")
    public void processVideoTask(TaskMessage message, Channel channel,
                                  @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        String taskId = message.getTaskId();
        log.info("[VideoTaskWorker] Processing task: taskId={}", taskId);

        try {
            Boolean cancelled = taskService.isCancelled(taskId).block();
            if (Boolean.TRUE.equals(cancelled)) {
                channel.basicAck(deliveryTag, false);
                return;
            }

            taskService.updateTaskStatus(taskId, TaskStatus.PROCESSING,
                    TaskService.TaskResult.builder().progress(0).build()).block();

            Map<String, Object> params = message.getParams();
            String thirdPartyTaskId = modelGatewayClient.submitVideoTask(
                    message.getModelId(), params,
                    message.getUserId(), message.getTenantId(),
                    message.getTraceId(), taskId
            ).block();

            if (thirdPartyTaskId == null || thirdPartyTaskId.isBlank()) {
                throw new RuntimeException("submitVideoTask returned empty thirdPartyTaskId");
            }

            String provider = extractProvider(message.getModelId());
            final String finalThirdPartyTaskId = thirdPartyTaskId;
            String[] finalResult = {null};
            String[] finalError = {null};

            Flux.interval(POLL_INTERVAL)
                    .take(MAX_POLL_COUNT)
                    .flatMap(i -> modelGatewayClient.queryTaskStatus(provider, finalThirdPartyTaskId).flux())
                    .takeUntil(s -> "SUCCESS".equals(s.getStatus()) || "FAILED".equals(s.getStatus()))
                    .last()
                    .doOnSuccess(status -> {
                        if ("SUCCESS".equals(status.getStatus()) && status.getResultUrls() != null
                                && !status.getResultUrls().isEmpty()) {
                            finalResult[0] = status.getResultUrls().get(0);
                        } else {
                            finalError[0] = status.getFriendlyError() != null
                                    ? status.getFriendlyError() : "视频生成失败，请稍后重试";
                        }
                    })
                    .block(Duration.ofHours(2).plusMinutes(5));

            if (finalResult[0] != null) {
                taskService.updateTaskStatus(taskId, TaskStatus.SUCCESS,
                        TaskService.TaskResult.builder()
                                .progress(100).fileUrl(finalResult[0])
                                .thirdPartyTaskId(finalThirdPartyTaskId).build()).block();
            } else {
                taskService.updateTaskStatus(taskId, TaskStatus.FAILED,
                        TaskService.TaskResult.builder()
                                .errorMessage(finalError[0] != null ? finalError[0] : "视频生成失败")
                                .thirdPartyTaskId(finalThirdPartyTaskId).build()).block();
            }

            channel.basicAck(deliveryTag, false);

        } catch (Exception e) {
            log.error("[VideoTaskWorker] Error processing task: taskId={}", taskId, e);
            try {
                taskService.updateTaskStatus(taskId, TaskStatus.FAILED,
                        TaskService.TaskResult.builder()
                                .errorMessage("视频生成失败，请稍后重试")
                                .rawError(e.getMessage()).build()).block();
                channel.basicNack(deliveryTag, false, false);
            } catch (IOException ex) {
                log.error("[VideoTaskWorker] Failed to NACK", ex);
            }
        }
    }

    private String extractProvider(String modelId) {
        if (modelId.startsWith("doubao")) return "volcengine";
        return "openai";
    }
}
