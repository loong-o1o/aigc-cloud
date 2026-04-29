package com.aigc.base.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 模型类型枚举
 */
@Getter
@RequiredArgsConstructor
public enum ModelType {

    TEXT("text", "文本生成"),
    IMAGE("image", "图像生成"),
    AUDIO("audio", "音频/语音生成"),
    VIDEO("video", "视频生成"),
    EMBEDDING("embedding", "向量化");

    private final String code;
    private final String desc;

    /**
     * 是否为异步任务类型（需要MQ处理）
     */
    public boolean isAsync() {
        return this == IMAGE || this == VIDEO || this == AUDIO;
    }

    /**
     * 是否支持流式输出
     */
    public boolean isStreamable() {
        return this == TEXT;
    }
}
