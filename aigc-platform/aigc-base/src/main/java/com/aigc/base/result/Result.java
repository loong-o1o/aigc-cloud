package com.aigc.base.result;

import com.aigc.base.enums.ErrorCode;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Getter;
import lombok.ToString;

import java.io.Serial;
import java.io.Serializable;

/**
 * 统一API响应体
 *
 * @param <T> 响应数据类型
 */
@Getter
@ToString
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Result<T> implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /** 业务状态码，0表示成功 */
    private final int code;

    /** 提示信息 */
    private final String message;

    /** 响应数据 */
    private final T data;

    /** 链路追踪ID */
    private String traceId;

    /** 响应时间戳（毫秒） */
    private final long timestamp;

    private Result(int code, String message, T data) {
        this.code = code;
        this.message = message;
        this.data = data;
        this.timestamp = System.currentTimeMillis();
    }

    // ==================== 成功响应 ====================

    public static <T> Result<T> success() {
        return new Result<>(ErrorCode.SUCCESS.getCode(), ErrorCode.SUCCESS.getMessage(), null);
    }

    public static <T> Result<T> success(T data) {
        return new Result<>(ErrorCode.SUCCESS.getCode(), ErrorCode.SUCCESS.getMessage(), data);
    }

    public static <T> Result<T> success(T data, String message) {
        return new Result<>(ErrorCode.SUCCESS.getCode(), message, data);
    }

    // ==================== 失败响应 ====================

    public static <T> Result<T> fail(ErrorCode errorCode) {
        return new Result<>(errorCode.getCode(), errorCode.getMessage(), null);
    }

    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }

    public static <T> Result<T> fail(ErrorCode errorCode, String detailMessage) {
        return new Result<>(errorCode.getCode(), detailMessage, null);
    }

    // ==================== 工具方法 ====================

    public boolean isSuccess() {
        return this.code == ErrorCode.SUCCESS.getCode();
    }

    public Result<T> withTraceId(String traceId) {
        this.traceId = traceId;
        return this;
    }
}
