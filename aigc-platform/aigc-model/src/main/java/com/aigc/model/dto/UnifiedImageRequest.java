package com.aigc.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一图像生成请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnifiedImageRequest {

    /** 平台内部模型ID */
    private String modelId;

    /** 图像描述提示词 */
    private String prompt;

    /** 负向提示词（不希望出现的内容） */
    private String negativePrompt;

    /** 图像宽度（像素，默认 1024） */
    @Builder.Default
    private Integer width = 1024;

    /** 图像高度（像素，默认 1024） */
    @Builder.Default
    private Integer height = 1024;

    /** 生成数量（默认 1，最多 4） */
    @Builder.Default
    private Integer n = 1;

    /** 图像风格（如 realistic、anime、oil-painting） */
    private String style;

    /** 参考图像 URL（图生图时使用） */
    private String referenceImageUrl;

    /** 参考图像权重（0.0-1.0，图生图时使用） */
    private Double referenceStrength;

    /** 链路追踪 ID */
    private String traceId;

    /** 用户 ID */
    private Long userId;

    /** 租户 ID */
    private Long tenantId;

    /** 关联任务 ID（由 aigc-task 服务传入） */
    private String taskId;
}
