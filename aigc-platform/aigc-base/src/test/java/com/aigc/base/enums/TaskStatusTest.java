package com.aigc.base.enums;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("TaskStatus 任务状态枚举测试")
class TaskStatusTest {

    @Test
    @DisplayName("终态判断")
    void isTerminal() {
        assertThat(TaskStatus.SUCCESS.isTerminal()).isTrue();
        assertThat(TaskStatus.FAILED.isTerminal()).isTrue();
        assertThat(TaskStatus.TIMEOUT.isTerminal()).isTrue();
        assertThat(TaskStatus.CANCELLED.isTerminal()).isTrue();
        assertThat(TaskStatus.PENDING.isTerminal()).isFalse();
        assertThat(TaskStatus.PROCESSING.isTerminal()).isFalse();
    }

    @Test
    @DisplayName("活跃态判断")
    void isActive() {
        assertThat(TaskStatus.PENDING.isActive()).isTrue();
        assertThat(TaskStatus.PROCESSING.isActive()).isTrue();
        assertThat(TaskStatus.SUCCESS.isActive()).isFalse();
    }
}
