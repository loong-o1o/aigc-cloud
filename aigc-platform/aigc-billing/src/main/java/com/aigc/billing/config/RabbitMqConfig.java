package com.aigc.billing.config;

import com.aigc.base.constants.MqConstants;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 计费服务 RabbitMQ 配置
 *
 * <p>声明计费事件队列，消费 aigc-model/aigc-task 发布的计费事件。
 */
@Configuration
public class RabbitMqConfig {

    /** 计费事件队列 */
    @Bean
    public Queue billingEventQueue() {
        return QueueBuilder.durable(MqConstants.BILLING_EVENT_QUEUE).build();
    }

    /** 计费事件交换机 */
    @Bean
    public DirectExchange billingEventExchange() {
        return ExchangeBuilder
                .directExchange(MqConstants.BILLING_EVENT_EXCHANGE)
                .durable(true)
                .build();
    }

    @Bean
    public Binding billingEventBinding() {
        return BindingBuilder
                .bind(billingEventQueue())
                .to(billingEventExchange())
                .with(MqConstants.BILLING_EVENT_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    /** 计费事件消费者容器工厂（自动 ACK，事务保证幂等） */
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter());
        factory.setAcknowledgeMode(AcknowledgeMode.AUTO);
        factory.setConcurrentConsumers(3);
        factory.setMaxConcurrentConsumers(10);
        factory.setPrefetchCount(10);
        return factory;
    }
}
