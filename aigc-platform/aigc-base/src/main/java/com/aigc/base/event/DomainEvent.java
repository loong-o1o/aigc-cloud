package com.aigc.base.event;

import lombok.Getter;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.util.UUID;

/**
 * 领域事件基类
 * <p>
 * 所有领域事件继承此类。
 * 本地事件通过 Spring ApplicationEvent 发布，
 * 跨服务事件通过 RabbitMQ 发布。
 */
@Getter
public abstract class DomainEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 事件唯一ID（用于幂等处理） */
    private final String eventId;

    /** 事件类型（如 "billing.usage.recorded"） */
    private final String eventType;

    /** 事件发生时间 */
    private final Instant occurredAt;

    protected DomainEvent(String eventType) {
        this.eventId = UUID.randomUUID().toString();
        this.eventType = eventType;
        this.occurredAt = Instant.now();
    }
}
