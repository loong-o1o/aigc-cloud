package com.aigc.admin.domain;

import com.aigc.base.entity.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 管理员用户实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("admin_user")
public class AdminUser extends BaseEntity {

    /** 登录账号 */
    private String account;

    /** 密码（BCrypt 加密） */
    private String password;

    /** 显示名称 */
    private String displayName;

    /** 角色（SUPER_ADMIN / ADMIN / OPERATOR） */
    private String role;

    /** 账号状态（ACTIVE / DISABLED） */
    private String status;

    /** 最后登录时间 */
    private java.time.LocalDateTime lastLoginTime;

    /** 最后登录 IP */
    private String lastLoginIp;
}
