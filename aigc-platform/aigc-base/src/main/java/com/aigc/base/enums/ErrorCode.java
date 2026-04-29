package com.aigc.base.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 统一错误码枚举
 * <p>
 * 分段规则：
 * 0        - 成功
 * 1000-1999 - 通用错误
 * 2000-2999 - 用户/业务错误
 * 3000-3999 - 模型服务错误
 * 4000-4999 - 任务服务错误
 * 5000-5999 - 计费服务错误
 * 6000-6999 - 文件服务错误
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    // ==================== 成功 ====================
    SUCCESS(0, "成功"),

    // ==================== 通用错误 1000-1999 ====================
    PARAM_ERROR(1001, "参数错误"),
    UNAUTHORIZED(1002, "未认证，请先登录"),
    FORBIDDEN(1003, "无权限访问"),
    NOT_FOUND(1004, "资源不存在"),
    METHOD_NOT_ALLOWED(1005, "请求方法不支持"),
    TOO_MANY_REQUESTS(1006, "请求过于频繁，请稍后重试"),
    SYSTEM_ERROR(1999, "系统内部错误，请联系客服"),

    // ==================== 用户/业务错误 2000-2999 ====================
    USER_NOT_FOUND(2001, "用户不存在"),
    QUOTA_EXCEEDED(2002, "配额已用尽，请升级套餐"),
    USER_BANNED(2003, "账号已被封禁，请联系客服"),
    USER_ALREADY_EXISTS(2004, "用户已存在"),
    PASSWORD_ERROR(2005, "密码错误"),
    VERIFICATION_CODE_ERROR(2006, "验证码错误或已过期"),
    TASK_NOT_BELONG_TO_USER(2007, "无权操作此任务"),

    // ==================== 模型服务错误 3000-3999 ====================
    MODEL_UNAVAILABLE(3001, "模型服务暂不可用，请稍后重试"),
    MODEL_PARAM_ERROR(3002, "模型参数错误，请检查输入"),
    MODEL_TIMEOUT(3003, "模型调用超时，请重试"),
    MODEL_CONTENT_VIOLATION(3004, "内容不符合平台规范，请修改后重试"),
    MODEL_RATE_LIMIT(3005, "模型调用频率超限，请稍后重试"),
    MODEL_CONTEXT_TOO_LONG(3006, "输入内容过长，请缩短后重试"),
    MODEL_NOT_FOUND(3007, "指定模型不存在或已下线"),
    MODEL_CIRCUIT_OPEN(3008, "模型服务熔断中，已切换备用模型"),

    // ==================== 任务服务错误 4000-4999 ====================
    TASK_NOT_FOUND(4001, "任务不存在"),
    TASK_CANCELLED(4002, "任务已取消"),
    TASK_TIMEOUT(4003, "任务处理超时，请重新提交"),
    TASK_FAILED(4004, "任务处理失败，请查看错误详情"),
    TASK_ALREADY_COMPLETED(4005, "任务已完成，无法取消"),
    TASK_QUEUE_FULL(4006, "任务队列已满，请稍后提交"),

    // ==================== 计费服务错误 5000-5999 ====================
    QUOTA_LIMIT(5001, "配额超限，请升级套餐或联系管理员"),
    BILL_ERROR(5002, "账单生成失败"),
    BILLING_RULE_NOT_FOUND(5003, "计费规则未配置"),

    // ==================== 文件服务错误 6000-6999 ====================
    FILE_UPLOAD_FAILED(6001, "文件上传失败，请重试"),
    FILE_NOT_FOUND(6002, "文件不存在或已过期"),
    FILE_TYPE_NOT_SUPPORTED(6003, "不支持的文件类型"),
    FILE_SIZE_EXCEEDED(6004, "文件大小超出限制");

    /** 错误码 */
    private final int code;

    /** 错误信息 */
    private final String message;
}
