package com.aigc.task.config;

import com.aigc.base.constants.MqConstants;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

/**
 * RabbitMQ 配置
 *
 * <p>声明 Exchange、Queue、Binding 及死信队列（DLQ）。
 * Spring AMQP 会在启动时自动创建不存在的队列和交换机。
 */
@Configuration
public class RabbitMqConfig {

    // ==================== Exchange ====================

    /** 任务主交换机（Direct） */
    @Bean
    public DirectExchange taskExchange() {
        return ExchangeBuilder
                .directExchange(MqConstants.TASK_EXCHANGE)
                .durable(true)
                .build();
    }

    /** 死信交换机（DLX） */
    @Bean
    public DirectExchange taskDeadLetterExchange() {
        return ExchangeBuilder
                .directExchange(MqConstants.TASK_DLX_EXCHANGE)
                .durable(true)
                .build();
    }

    // ==================== 图像任务队列 ====================

    @Bean
    public Queue imageTaskQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", MqConstants.TASK_DLX_EXCHANGE);
        args.put("x-dead-letter-routing-key", MqConstants.TASK_DLQ_ROUTING_KEY);
        args.put("x-message-ttl", 3600000); // 1小时
        return QueueBuilder.durable(MqConstants.TASK_IMAGE_QUEUE)
                .withArguments(args)
                .build();
    }

    @Bean
    public Binding imageTaskBinding() {
        return BindingBuilder
                .bind(imageTaskQueue())
                .to(taskExchange())
                .with(MqConstants.TASK_IMAGE_ROUTING_KEY);
    }

    // ==================== 视频任务队列 ====================

    @Bean
    public Queue videoTaskQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", MqConstants.TASK_DLX_EXCHANGE);
        args.put("x-dead-letter-routing-key", MqConstants.TASK_DLQ_ROUTING_KEY);
        args.put("x-message-ttl", 7200000); // 2小时
        return QueueBuilder.durable(MqConstants.TASK_VIDEO_QUEUE)
                .withArguments(args)
                .build();
    }

    @Bean
    public Binding videoTaskBinding() {
        return BindingBuilder
                .bind(videoTaskQueue())
                .to(taskExchange())
                .with(MqConstants.TASK_VIDEO_ROUTING_KEY);
    }

    // ==================== 音频任务队列 ====================

    @Bean
    public Queue audioTaskQueue() {
        Map<String, Object> args = new HashMap<>();
        args.put("x-dead-letter-exchange", MqConstants.TASK_DLX_EXCHANGE);
        args.put("x-dead-letter-routing-key", MqConstants.TASK_DLQ_ROUTING_KEY);
        args.put("x-message-ttl", 1800000); // 30分钟
        return QueueBuilder.durable(MqConstants.TASK_AUDIO_QUEUE)
                .withArguments(args)
                .build();
    }

    @Bean
    public Binding audioTaskBinding() {
        return BindingBuilder
                .bind(audioTaskQueue())
                .to(taskExchange())
                .with(MqConstants.TASK_AUDIO_ROUTING_KEY);
    }

    // ==================== 死信队列（DLQ） ====================

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(MqConstants.TASK_DLQ_QUEUE).build();
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder
                .bind(deadLetterQueue())
                .to(taskDeadLetterExchange())
                .with(MqConstants.TASK_DLQ_ROUTING_KEY);
    }

    // ==================== 消息转换器 ====================

    /** 使用 JSON 序列化消息体 */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        // 消息发送失败时回调（需开启 publisher-confirms）
        template.setConfirmCallback((correlationData, ack, cause) -> {
            if (!ack) {
                // 生产环境应记录日志并告警
                System.err.println("[RabbitMQ] Message not confirmed: " + cause);
            }
        });
        return template;
    }

    /** Worker 监听器容器工厂（手动 ACK） */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter());
        factory.setAcknowledgeMode(AcknowledgeMode.MANUAL);
        factory.setConcurrentConsumers(2);
        factory.setMaxConcurrentConsumers(10);
        factory.setPrefetchCount(5);
        return factory;
    }
}
