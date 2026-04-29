package com.aigc.base.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * RabbitMQ 消息基类
 * <p>
 * 所有跨服务 MQ 消息继承此类。
 * messageId 用于消费端幂等去重。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MqMessage implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 消息唯一ID（幂等键，消费端基于此去重） */
    @Builder.Default
    private String messageId = UUID.randomUUID().toString();

    /** 消息类型 */
    private String messageType;

    /** 消息发送时间 */
    @Builder.Default
    private Instant timestamp = Instant.now();

    /** 消息体（具体业务数据） */
    private Object payload;

    /** 重试次数（消费失败时递增） */
    @Builder.Default
    private int retryCount = 0;
}
