package com.aigc.base.constants;

/**
 * RabbitMQ Exchange / Queue / RoutingKey 常量
 * <p>
 * 命名规范：
 * Exchange: aigc.{业务}.exchange
 * Queue:    aigc.{业务}.{类型}.queue
 * Key:      aigc.{业务}.{动作}
 */
public final class MqConstants {

    private MqConstants() {}

    // ==================== 任务相关 ====================
    /** 任务Exchange（Topic类型） */
    public static final String TASK_EXCHANGE = "aigc.task.exchange";

    /** 图像任务队列 */
    public static final String TASK_IMAGE_QUEUE = "aigc.task.image.queue";
    public static final String TASK_IMAGE_ROUTING_KEY = "aigc.task.image";

    /** 视频任务队列 */
    public static final String TASK_VIDEO_QUEUE = "aigc.task.video.queue";
    public static final String TASK_VIDEO_ROUTING_KEY = "aigc.task.video";

    /** 音频任务队列 */
    public static final String TASK_AUDIO_QUEUE = "aigc.task.audio.queue";
    public static final String TASK_AUDIO_ROUTING_KEY = "aigc.task.audio";

    /** 任务死信Exchange */
    public static final String TASK_DLX_EXCHANGE = "aigc.task.dlx.exchange";
    public static final String TASK_DLX_QUEUE = "aigc.task.dlx.queue";
    public static final String TASK_DLQ_ROUTING_KEY = "aigc.task.dlx";
    public static final String TASK_DLQ_QUEUE = "aigc.task.dlq.queue";

    // ==================== 计费相关 ====================
    /** 计费事件Exchange（Direct类型） */
    public static final String BILLING_EVENT_EXCHANGE = "aigc.billing.event.exchange";

    /** 计费事件队列 */
    public static final String BILLING_EVENT_QUEUE = "aigc.billing.event.queue";
    public static final String BILLING_EVENT_ROUTING_KEY = "aigc.billing.event";

    /** 计费用量Exchange（Fanout类型） */
    public static final String BILLING_EXCHANGE = "aigc.billing.exchange";
    public static final String BILLING_USAGE_QUEUE = "aigc.billing.usage.queue";
    public static final String BILLING_USAGE_ROUTING_KEY = "aigc.billing.usage";

    // ==================== 通知相关 ====================
    /** 通知Exchange */
    public static final String NOTIFICATION_EXCHANGE = "aigc.notification.exchange";

    /** 站内通知队列 */
    public static final String NOTIFICATION_INBOX_QUEUE = "aigc.notification.inbox.queue";
    public static final String NOTIFICATION_INBOX_ROUTING_KEY = "aigc.notification.inbox";
}
