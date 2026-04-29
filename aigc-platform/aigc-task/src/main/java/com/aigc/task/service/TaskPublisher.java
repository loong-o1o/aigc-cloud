package com.aigc.task.service;

import com.aigc.base.constants.MqConstants;
import com.aigc.task.dto.TaskMessage;
import com.aigc.task.enums.TaskType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

/**
 * 任务消息发布者
 *
 * <p>将任务消息发布到 RabbitMQ 对应队列。
 * 消息持久化（deliveryMode=2），确保 RabbitMQ 重启后消息不丢失。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TaskPublisher {

    private final RabbitTemplate rabbitTemplate;

    /**
     * 发布任务消息到对应队列
     */
    public void publish(TaskMessage message) {
        String routingKey = getRoutingKey(message.getTaskType());

        try {
            rabbitTemplate.convertAndSend(
                    MqConstants.TASK_EXCHANGE,
                    routingKey,
                    message
            );
            log.info("[TaskPublisher] Task published: taskId={}, type={}, routingKey={}",
                    message.getTaskId(), message.getTaskType(), routingKey);
        } catch (Exception e) {
            log.error("[TaskPublisher] Failed to publish task: taskId={}", message.getTaskId(), e);
            throw new RuntimeException("任务入队失败，请稍后重试", e);
        }
    }

    private String getRoutingKey(TaskType taskType) {
        return switch (taskType) {
            case IMAGE -> MqConstants.TASK_IMAGE_ROUTING_KEY;
            case VIDEO -> MqConstants.TASK_VIDEO_ROUTING_KEY;
            case AUDIO -> MqConstants.TASK_AUDIO_ROUTING_KEY;
        };
    }
}
