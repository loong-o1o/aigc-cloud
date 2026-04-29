package com.aigc.task.service;

import com.aigc.task.dto.TaskStatusEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.codec.ServerSentEvent;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * TaskSseService 单元测试
 */
@DisplayName("TaskSseService - SSE推送服务测试")
class TaskSseServiceTest {

    private TaskSseService sseService;

    @BeforeEach
    void setUp() {
        sseService = new TaskSseService();
    }

    @Test
    @DisplayName("订阅后推送事件应能收到")
    void shouldReceiveEventAfterSubscribe() {
        String taskId = "test-task-001";

        Flux<ServerSentEvent<TaskStatusEvent>> flux = sseService.subscribe(taskId);

        TaskStatusEvent event = TaskStatusEvent.builder()
                .taskId(taskId)
                .status("PROCESSING")
                .progress(50)
                .timestamp(System.currentTimeMillis())
                .build();

        // 异步推送事件
        new Thread(() -> {
            try {
                Thread.sleep(100);
                sseService.pushEvent(taskId, event);
                // 推送终态事件关闭连接
                sseService.pushEvent(taskId, TaskStatusEvent.builder()
                        .taskId(taskId).status("SUCCESS").progress(100)
                        .fileUrl("https://example.com/image.jpg")
                        .timestamp(System.currentTimeMillis()).build());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();

        StepVerifier.create(flux.timeout(Duration.ofSeconds(3)))
                .expectNextMatches(sse -> sse.data() != null
                        && "PROCESSING".equals(sse.data().getStatus()))
                .expectNextMatches(sse -> sse.data() != null
                        && "SUCCESS".equals(sse.data().getStatus()))
                .verifyComplete();
    }

    @Test
    @DisplayName("终态事件后 SSE 连接应自动关闭")
    void shouldCloseConnectionOnTerminalStatus() {
        String taskId = "test-task-002";

        Flux<ServerSentEvent<TaskStatusEvent>> flux = sseService.subscribe(taskId);

        new Thread(() -> {
            try {
                Thread.sleep(50);
                sseService.pushEvent(taskId, TaskStatusEvent.builder()
                        .taskId(taskId).status("FAILED")
                        .errorMessage("生成失败")
                        .timestamp(System.currentTimeMillis()).build());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }).start();

        StepVerifier.create(flux.timeout(Duration.ofSeconds(3)))
                .expectNextMatches(sse -> sse.data() != null && "FAILED".equals(sse.data().getStatus()))
                .verifyComplete();

        // 验证 Sink 已被清理
        assertThat(sseService.getActiveSinkCount()).isEqualTo(0);
    }

    @Test
    @DisplayName("无订阅者时推送事件不应抛出异常")
    void shouldNotThrowWhenNoSubscriber() {
        // 不应抛出异常
        sseService.pushEvent("non-existent-task", TaskStatusEvent.builder()
                .taskId("non-existent-task")
                .status("PROCESSING")
                .build());
    }

    @Test
    @DisplayName("cleanup 应关闭 Sink 并清理映射")
    void shouldCleanupSink() {
        String taskId = "test-task-003";
        sseService.subscribe(taskId); // 创建 Sink

        assertThat(sseService.getActiveSinkCount()).isEqualTo(1);

        sseService.cleanup(taskId);

        assertThat(sseService.getActiveSinkCount()).isEqualTo(0);
    }
}
