package com.aigc.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一模型响应（非流式）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnifiedResponse {

    /** 生成的文本内容（文本模型） */
    private String content;

    /** 输入 Token 数 */
    private Integer inputTokens;

    /** 输出 Token 数 */
    private Integer outputTokens;

    /** 第三方任务 ID（异步任务，如图像/视频生成） */
    private String thirdPartyTaskId;

    /** 结束原因（stop / length / content_filter） */
    private String finishReason;

    /** 模型实际使用的版本 */
    private String modelVersion;
}
