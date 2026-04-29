package com.aigc.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一音频（TTS）生成请求
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnifiedAudioRequest {

    /** 平台内部模型ID */
    private String modelId;

    /** 待转换的文本内容 */
    private String text;

    /** 音色 ID（如 zh_female_shuangkuaisisi） */
    private String voiceId;

    /** 语速（0.5-2.0，默认 1.0） */
    @Builder.Default
    private Double speed = 1.0;

    /** 音量（0.0-2.0，默认 1.0） */
    @Builder.Default
    private Double volume = 1.0;

    /** 音调（-12 到 12，默认 0） */
    @Builder.Default
    private Integer pitch = 0;

    /** 输出格式（mp3/wav/pcm，默认 mp3） */
    @Builder.Default
    private String format = "mp3";

    /** 采样率（Hz，默认 24000） */
    @Builder.Default
    private Integer sampleRate = 24000;

    /** 链路追踪 ID */
    private String traceId;

    /** 用户 ID */
    private Long userId;

    /** 租户 ID */
    private Long tenantId;

    /** 关联任务 ID */
    private String taskId;
}
