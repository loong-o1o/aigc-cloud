package com.aigc.base.context;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.List;

/**
 * 用户安全上下文
 * <p>
 * 基于 ThreadLocal 传递当前登录用户信息。
 * 由 API 网关解析 JWT Token 后注入请求 Header，
 * 各服务的拦截器从 Header 中解析并存入 ThreadLocal。
 * <p>
 * 注意：WebFlux 响应式环境请使用 {@link ReactiveUserContext}
 */
public final class UserContext {

    private static final ThreadLocal<UserInfo> USER_INFO = new ThreadLocal<>();

    private UserContext() {}

    public static void set(UserInfo userInfo) {
        USER_INFO.set(userInfo);
        // 同步设置租户上下文
        if (userInfo != null && userInfo.getTenantId() != null) {
            TenantContext.set(userInfo.getTenantId());
        }
    }

    public static UserInfo get() {
        return USER_INFO.get();
    }

    public static Long getUserId() {
        UserInfo info = USER_INFO.get();
        return info != null ? info.getUserId() : null;
    }

    public static Long getTenantId() {
        UserInfo info = USER_INFO.get();
        return info != null ? info.getTenantId() : null;
    }

    public static boolean hasRole(String role) {
        UserInfo info = USER_INFO.get();
        return info != null && info.getRoles() != null && info.getRoles().contains(role);
    }

    public static void clear() {
        USER_INFO.remove();
        TenantContext.clear();
    }

    /**
     * 用户信息载体
     */
    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserInfo {

        /** 用户ID */
        private Long userId;

        /** 租户ID（个人用户与租户ID相同，子账户指向父租户） */
        private Long tenantId;

        /** 用户名 */
        private String username;

        /** 角色列表 */
        @Builder.Default
        private List<String> roles = Collections.emptyList();

        /** 权限列表 */
        @Builder.Default
        private List<String> permissions = Collections.emptyList();
    }
}
