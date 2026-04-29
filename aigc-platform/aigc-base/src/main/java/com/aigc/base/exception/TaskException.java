package com.aigc.base.exception;

import com.aigc.base.enums.ErrorCode;

/** 任务服务异常 */
public class TaskException extends BizException {
    public TaskException(ErrorCode errorCode) { super(errorCode); }
    public TaskException(int code, String message) { super(code, message); }
    public TaskException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message);
        initCause(cause);
    }
}
