package com.aigc.base.exception;

import com.aigc.base.enums.ErrorCode;

/** 计费服务异常 */
public class BillingException extends BizException {
    public BillingException(ErrorCode errorCode) { super(errorCode); }
    public BillingException(int code, String message) { super(code, message); }
    public BillingException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message);
        initCause(cause);
    }
}
