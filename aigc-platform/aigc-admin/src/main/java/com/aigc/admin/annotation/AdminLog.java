package com.aigc.admin.annotation;

import java.lang.annotation.*;

/**
 * 管理员操作日志注解
 *
 * <p>标注在 Controller 方法上，由 {@link com.aigc.admin.aspect.AdminLogAspect} 拦截，
 * 自动记录操作人、操作内容、请求参数、操作结果到 admin_operation_log 表。
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface AdminLog {

    /** 操作描述 */
    String value() default "";
}
