package com.aigc.business.domain;

import com.aigc.base.entity.BaseTenantEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 用户实体
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("user")
public class User extends BaseTenantEntity {

    /** 手机号 */
    private String phone;

    /** 邮箱 */
    private String email;

    /** 用户名（昵称） */
    private String username;

    /** 密码（BCrypt 加密） */
    private String password;

    /** 头像 URL */
    private String avatarUrl;

    /** 账号状态（ACTIVE/BANNED） */
    private String status;

    /** 封禁原因 */
    private String banReason;

    /** 封禁时间 */
    private LocalDateTime banTime;

    /** 最后登录时间 */
    private LocalDateTime lastLoginTime;

    /** 登录失败次数（防暴力破解） */
    private Integer loginFailCount;

    /** 账号锁定到期时间 */
    private LocalDateTime lockUntil;
}
