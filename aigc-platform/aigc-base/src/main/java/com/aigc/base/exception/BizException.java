package com.aigc.base.exception;

import com.aigc.base.enums.ErrorCode;
import lombok.Getter;

/**
 * 业务异常基类
 * <p>
 * 所有业务异常继承此类，由全局异常处理器统一处理并返回对应错误码。
 */
@Getter
public class BizException extends RuntimeException {

    private final int code;
    private final String message;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
        this.message = errorCode.getMessage();
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
        this.message = message;
    }

    public BizException(ErrorCode errorCode, String detailMessage) {
        super(detailMessage);
        this.code = errorCode.getCode();
        this.message = detailMessage;
    }

    public BizException(ErrorCode errorCode, Throwable cause) {
        super(errorCode.getMessage(), cause);
        this.code = errorCode.getCode();
        this.message = errorCode.getMessage();
    }
}
