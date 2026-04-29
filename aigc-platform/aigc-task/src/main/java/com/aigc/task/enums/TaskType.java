package com.aigc.task.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 任务类型枚举
 */
@Getter
@RequiredArgsConstructor
public enum TaskType {

    IMAGE("image", "图像生成"),
    VIDEO("video", "视频生成"),
    AUDIO("audio", "音频生成（TTS）");

    private final String routingKey;
    private final String description;
}
