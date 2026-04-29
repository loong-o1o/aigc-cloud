package com.aigc.base.exception;

import com.aigc.base.enums.ErrorCode;

/** 文件服务异常 */
public class FileException extends BizException {
    public FileException(ErrorCode errorCode) { super(errorCode); }
    public FileException(int code, String message) { super(code, message); }
    public FileException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message);
        initCause(cause);
    }
}
