package com.aigc.base.exception;

import com.aigc.base.enums.ErrorCode;

/**
 * 模型服务异常
 */
public class ModelException extends BizException {

    /** 第三方平台原始错误信息（用于运维排查） */
    private final String rawError;

    /** 第三方平台任务ID */
    private final String apiTaskId;

    public ModelException(ErrorCode errorCode) {
        super(errorCode);
        this.rawError = null;
        this.apiTaskId = null;
    }

    public ModelException(ErrorCode errorCode, String rawError) {
        super(errorCode);
        this.rawError = rawError;
        this.apiTaskId = null;
    }

    public ModelException(ErrorCode errorCode, String rawError, String apiTaskId) {
        super(errorCode);
        this.rawError = rawError;
        this.apiTaskId = apiTaskId;
    }

    public ModelException(int code, String friendlyMessage, String rawError) {
        super(code, friendlyMessage);
        this.rawError = rawError;
        this.apiTaskId = null;
    }

    public String getRawError() {
        return rawError;
    }

    public String getApiTaskId() {
        return apiTaskId;
    }
}
