package com.aigc.model.error;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.exception.ModelException;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.util.Map;

/**
 * 模型错误双语翻译器
 *
 * <p>将各厂商的原始错误信息映射为：
 * <ul>
 *   <li>rawError：原始错误（运维排查用）</li>
 *   <li>friendlyMessage：中文友好提示（用户展示用）</li>
 *   <li>isRetryable：是否可重试</li>
 * </ul>
 */
@Slf4j
@Component
public class ModelErrorTranslator {

    /**
     * 错误关键词 → 中文友好提示映射表
     * Key 为小写，匹配时忽略大小写
     */
    private static final Map<String, FriendlyError> ERROR_MAP = Map.ofEntries(
            Map.entry("rate_limit_exceeded", new FriendlyError("当前请求量过大，请稍后重试", true)),
            Map.entry("rate limit", new FriendlyError("当前请求量过大，请稍后重试", true)),
            Map.entry("content_policy_violation", new FriendlyError("内容不符合平台规范，请修改后重试", false)),
            Map.entry("content policy", new FriendlyError("内容不符合平台规范，请修改后重试", false)),
            Map.entry("context_length_exceeded", new FriendlyError("输入内容过长，请缩短后重试", false)),
            Map.entry("context length", new FriendlyError("输入内容过长，请缩短后重试", false)),
            Map.entry("model_not_found", new FriendlyError("所选模型暂不可用，请选择其他模型", false)),
            Map.entry("model not found", new FriendlyError("所选模型暂不可用，请选择其他模型", false)),
            Map.entry("insufficient_quota", new FriendlyError("模型服务配额不足，请联系管理员", false)),
            Map.entry("invalid_api_key", new FriendlyError("模型服务配置异常，请联系管理员", false)),
            Map.entry("timeout", new FriendlyError("模型调用超时，请稍后重试", true)),
            Map.entry("service_unavailable", new FriendlyError("模型服务暂时不可用，请稍后重试", true)),
            Map.entry("internal_server_error", new FriendlyError("模型服务内部错误，请稍后重试", true))
    );

    /**
     * HTTP 状态码 → 中文友好提示映射
     */
    private static final Map<Integer, FriendlyError> HTTP_STATUS_MAP = Map.of(
            429, new FriendlyError("请求过于频繁，请稍后重试", true),
            500, new FriendlyError("模型服务内部错误，请稍后重试", true),
            502, new FriendlyError("模型服务暂时不可用，请稍后重试", true),
            503, new FriendlyError("模型服务暂时不可用，请稍后重试", true),
            504, new FriendlyError("模型调用超时，请稍后重试", true),
            400, new FriendlyError("请求参数错误，请检查输入", false),
            401, new FriendlyError("模型服务认证失败，请联系管理员", false),
            403, new FriendlyError("无权访问该模型，请联系管理员", false)
    );

    /**
     * 翻译异常为错误信息
     */
    public ModelErrorInfo translate(String provider, Throwable error) {
        if (error instanceof WebClientResponseException wce) {
            return translateHttpError(provider, wce);
        }

        if (error instanceof java.util.concurrent.TimeoutException) {
            return new ModelErrorInfo(
                    "Timeout: " + error.getMessage(),
                    "模型调用超时，请稍后重试",
                    true
            );
        }

        // 尝试从错误消息中匹配
        String rawError = error.getMessage() != null ? error.getMessage() : error.getClass().getSimpleName();
        FriendlyError friendly = matchByKeyword(rawError);
        return new ModelErrorInfo(rawError, friendly.message, friendly.retryable);
    }

    /**
     * 翻译 HTTP 错误
     */
    private ModelErrorInfo translateHttpError(String provider, WebClientResponseException wce) {
        int statusCode = wce.getStatusCode().value();
        String responseBody = wce.getResponseBodyAsString();
        String rawError = String.format("[%s] HTTP %d: %s", provider, statusCode, responseBody);

        // 优先按响应体关键词匹配
        FriendlyError friendly = matchByKeyword(responseBody);
        if (friendly == null) {
            // 按 HTTP 状态码匹配
            friendly = HTTP_STATUS_MAP.getOrDefault(statusCode,
                    new FriendlyError("模型调用失败，请稍后重试", false));
        }

        return new ModelErrorInfo(rawError, friendly.message, friendly.retryable);
    }

    /**
     * 将错误转换为 ModelException（供适配器层使用）
     */
    public ModelException translateToModelException(String provider, WebClientResponseException wce) {
        ModelErrorInfo errorInfo = translateHttpError(provider, wce);
        int statusCode = wce.getStatusCode().value();

        ErrorCode errorCode = statusCode == 429 ? ErrorCode.MODEL_RATE_LIMIT
                : statusCode >= 500 ? ErrorCode.MODEL_UNAVAILABLE
                : ErrorCode.MODEL_PARAM_ERROR;

        return new ModelException(errorCode, errorInfo.getFriendlyMessage(), errorInfo.getRawError());
    }

    /**
     * 按关键词匹配友好提示
     */
    private FriendlyError matchByKeyword(String text) {
        if (text == null) return null;
        String lowerText = text.toLowerCase();
        for (Map.Entry<String, FriendlyError> entry : ERROR_MAP.entrySet()) {
            if (lowerText.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    /**
     * 错误信息（含原始错误 + 中文友好提示 + 是否可重试）
     */
    @Data
    public static class ModelErrorInfo {
        private final String rawError;
        private final String friendlyMessage;
        private final boolean retryable;
    }

    private record FriendlyError(String message, boolean retryable) {}
}
