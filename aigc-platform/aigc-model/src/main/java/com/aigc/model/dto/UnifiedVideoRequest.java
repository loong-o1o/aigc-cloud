package com.aigc.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一视频生成请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnifiedVideoRequest {

    /** 平台内部模型ID */
    private String modelId;

    /** 视频描述提示词 */
    private String prompt;

    /** 负向提示词 */
    private String negativePrompt;

    /** 参考图像 URL（图生视频时使用） */
    private String referenceImageUrl;

    /** 视频时长（秒，默认 5） */
    @Builder.Default
    private Integer durationSeconds = 5;

    /** 视频分辨率（如 1280x720） */
    @Builder.Default
    private String resolution = "1280x720";

    /** 帧率（fps，默认 24） */
    @Builder.Default
    private Integer fps = 24;

    /** 链路追踪 ID */
    private String traceId;

    /** 用户 ID */
    private Long userId;

    /** 租户 ID */
    private Long tenantId;

    /** 关联任务 ID */
    private String taskId;
}
