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

import java.io.IOException;
import java.util.Map;

/**
 * 音频（TTS）任务 Worker
 *
 * <p>TTS 通常是同步接口，直接调用并获取音频字节，
 * 然后上传到文件存储服务。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AudioTaskWorker {

    private final TaskService taskService;
    private final ModelGatewayClient modelGatewayClient;

    @RabbitListener(queues = MqConstants.TASK_AUDIO_QUEUE,
            containerFactory = "rabbitListenerContainerFactory")
    public void processAudioTask(TaskMessage message, Channel channel,
                                  @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        String taskId = message.getTaskId();
        log.info("[AudioTaskWorker] Processing task: taskId={}", taskId);

        try {
            Boolean cancelled = taskService.isCancelled(taskId).block();
            if (Boolean.TRUE.equals(cancelled)) {
                channel.basicAck(deliveryTag, false);
                return;
            }

            taskService.updateTaskStatus(taskId, TaskStatus.PROCESSING,
                    TaskService.TaskResult.builder().progress(0).build()).block();

            Map<String, Object> params = message.getParams();

            // TTS 同步调用，直接获取音频字节
            byte[] audioBytes = modelGatewayClient.generateAudio(
                    message.getModelId(), params,
                    message.getUserId(), message.getTenantId(),
                    message.getTraceId(), taskId
            ).block();

            if (audioBytes == null || audioBytes.length == 0) {
                throw new RuntimeException("generateAudio returned empty bytes");
            }

            // 上传音频文件到文件存储服务
            String fileUrl = modelGatewayClient.uploadAudioFile(
                    audioBytes, taskId,
                    (String) params.getOrDefault("format", "mp3")
            ).block();

            taskService.updateTaskStatus(taskId, TaskStatus.SUCCESS,
                    TaskService.TaskResult.builder()
                            .progress(100)
                            .fileUrl(fileUrl)
                            .build()).block();

            log.info("[AudioTaskWorker] Task succeeded: taskId={}, fileUrl={}", taskId, fileUrl);
            channel.basicAck(deliveryTag, false);

        } catch (Exception e) {
            log.error("[AudioTaskWorker] Error processing task: taskId={}", taskId, e);
            try {
                taskService.updateTaskStatus(taskId, TaskStatus.FAILED,
                        TaskService.TaskResult.builder()
                                .errorMessage("音频生成失败，请稍后重试")
                                .rawError(e.getMessage()).build()).block();
                channel.basicNack(deliveryTag, false, false);
            } catch (IOException ex) {
                log.error("[AudioTaskWorker] Failed to NACK", ex);
            }
        }
    }
}
