package com.aigc.model.document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.Instant;

/**
 * 模型调用日志（MongoDB 文档）
 *
 * <p>记录每次模型调用的完整信息，用于：
 * <ul>
 *   <li>运维排查问题（原始错误信息）</li>
 *   <li>计费统计（Token 用量）</li>
 *   <li>性能分析（调用延迟）</li>
 *   <li>用户查询任务详情（第三方任务 ID）</li>
 * </ul>
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "model_call_log")
public class ModelCallLog {

    @Id
    private String id;

    /** 链路追踪 ID */
    @Indexed
    private String traceId;

    /** 关联任务 ID（异步任务） */
    @Indexed
    private String taskId;

    /** 用户 ID */
    @Indexed
    private Long userId;

    /** 租户 ID */
    @Indexed
    private Long tenantId;

    /** 平台内部模型 ID */
    private String modelId;

    /** 厂商标识 */
    private String provider;

    /** 模型类型（TEXT/IMAGE/AUDIO/VIDEO） */
    private String modelType;

    /** 调用结果（SUCCESS/FAILED/TIMEOUT） */
    private String responseStatus;

    /** 输入 Token 数（文本模型） */
    private Integer inputTokens;

    /** 输出 Token 数（文本模型） */
    private Integer outputTokens;

    /** 调用耗时（毫秒） */
    private Long latencyMs;

    /** 第三方任务 ID（异步任务，如图像/视频生成） */
    private String thirdPartyTaskId;

    /** 原始错误信息（失败时，运维可见） */
    private String rawError;

    /** 中文友好错误提示（失败时，用户可见） */
    private String friendlyError;

    /** 是否可重试 */
    private Boolean retryable;

    /** 记录时间 */
    @Indexed
    private Instant createdAt;
}
