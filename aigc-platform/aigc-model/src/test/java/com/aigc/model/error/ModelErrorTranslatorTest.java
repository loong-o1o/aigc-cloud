package com.aigc.model.error;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * ModelErrorTranslator 单元测试
 */
@DisplayName("ModelErrorTranslator - 双语错误翻译测试")
class ModelErrorTranslatorTest {

    private ModelErrorTranslator translator;

    @BeforeEach
    void setUp() {
        translator = new ModelErrorTranslator();
    }

    @Test
    @DisplayName("rate_limit_exceeded 应翻译为中文限流提示，且可重试")
    void shouldTranslateRateLimitError() {
        WebClientResponseException ex = WebClientResponseException.create(
                429, "Too Many Requests",
                null,
                "{\"error\": {\"code\": \"rate_limit_exceeded\"}}".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8
        );

        ModelErrorTranslator.ModelErrorInfo info = translator.translate("volcengine", ex);

        assertThat(info.getFriendlyMessage()).contains("请稍后重试");
        assertThat(info.isRetryable()).isTrue();
        assertThat(info.getRawError()).contains("429");
    }

    @Test
    @DisplayName("content_policy_violation 应翻译为内容违规提示，且不可重试")
    void shouldTranslateContentPolicyError() {
        WebClientResponseException ex = WebClientResponseException.create(
                400, "Bad Request",
                null,
                "{\"error\": {\"code\": \"content_policy_violation\"}}".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8
        );

        ModelErrorTranslator.ModelErrorInfo info = translator.translate("volcengine", ex);

        assertThat(info.getFriendlyMessage()).contains("内容不符合平台规范");
        assertThat(info.isRetryable()).isFalse();
    }

    @Test
    @DisplayName("503 状态码应翻译为服务不可用提示，且可重试")
    void shouldTranslate503Error() {
        WebClientResponseException ex = WebClientResponseException.create(
                503, "Service Unavailable",
                null,
                "Service temporarily unavailable".getBytes(StandardCharsets.UTF_8),
                StandardCharsets.UTF_8
        );

        ModelErrorTranslator.ModelErrorInfo info = translator.translate("openai", ex);

        assertThat(info.getFriendlyMessage()).contains("暂时不可用");
        assertThat(info.isRetryable()).isTrue();
    }

    @Test
    @DisplayName("超时异常应翻译为超时提示，且可重试")
    void shouldTranslateTimeoutException() {
        java.util.concurrent.TimeoutException ex = new java.util.concurrent.TimeoutException("Request timed out");

        ModelErrorTranslator.ModelErrorInfo info = translator.translate("volcengine", ex);

        assertThat(info.getFriendlyMessage()).contains("超时");
        assertThat(info.isRetryable()).isTrue();
    }

    @Test
    @DisplayName("未知错误应返回通用提示")
    void shouldReturnGenericMessageForUnknownError() {
        RuntimeException ex = new RuntimeException("Some unknown error occurred");

        ModelErrorTranslator.ModelErrorInfo info = translator.translate("volcengine", ex);

        assertThat(info.getFriendlyMessage()).isNotNull().isNotBlank();
        assertThat(info.getRawError()).contains("Some unknown error");
    }
}
