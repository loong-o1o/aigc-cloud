package com.aigc.base.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 任务状态枚举
 */
@Getter
@RequiredArgsConstructor
public enum TaskStatus {

    PENDING(0, "待处理"),
    PROCESSING(1, "处理中"),
    SUCCESS(2, "已完成"),
    FAILED(3, "已失败"),
    TIMEOUT(4, "已超时"),
    CANCELLED(5, "已取消");

    private final int code;
    private final String desc;

    public boolean isTerminal() {
        return this == SUCCESS || this == FAILED || this == TIMEOUT || this == CANCELLED;
    }

    public boolean isActive() {
        return this == PENDING || this == PROCESSING;
    }
}
