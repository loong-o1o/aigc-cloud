package com.aigc.admin.domain;

import com.aigc.base.entity.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 管理员操作日志实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("admin_operation_log")
public class AdminOperationLog extends BaseEntity {

    /** 管理员 ID */
    private Long adminId;

    /** 管理员账号 */
    private String adminAccount;

    /** 操作描述 */
    private String operation;

    /** 请求方法（GET/POST/PUT/DELETE） */
    private String method;

    /** 请求路径 */
    private String requestPath;

    /** 请求参数（JSON，脱敏后） */
    private String requestParams;

    /** 操作结果（SUCCESS/FAILED） */
    private String result;

    /** 错误信息（失败时） */
    private String errorMessage;

    /** 客户端 IP */
    private String clientIp;

    /** 耗时（毫秒） */
    private Long costMs;
}
