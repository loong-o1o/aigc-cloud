package com.aigc.base.context;

/**
 * 多租户上下文
 * <p>
 * 基于 ThreadLocal 传递当前请求的租户ID。
 * 在请求拦截器中注入，在请求结束时清理（防止内存泄漏）。
 * <p>
 * 注意：WebFlux 响应式环境请使用 {@link ReactiveTenantContext}
 */
public final class TenantContext {

    private static final ThreadLocal<Long> TENANT_ID = new ThreadLocal<>();

    private TenantContext() {}

    /**
     * 设置当前租户ID
     */
    public static void set(Long tenantId) {
        TENANT_ID.set(tenantId);
    }

    /**
     * 获取当前租户ID
     */
    public static Long get() {
        return TENANT_ID.get();
    }

    /**
     * 清理当前线程的租户上下文（必须在请求结束时调用）
     */
    public static void clear() {
        TENANT_ID.remove();
    }

    /**
     * 判断是否已设置租户ID
     */
    public static boolean hasTenant() {
        return TENANT_ID.get() != null;
    }
}
