package com.aigc.base.context;

import reactor.core.publisher.Mono;
import reactor.util.context.Context;

/**
 * 响应式用户上下文（WebFlux 专用）
 * <p>
 * WebFlux 中不能使用 ThreadLocal，改用 Reactor Context 传递用户信息。
 * 使用方式：
 * <pre>
 * // 写入上下文
 * Mono.just(data)
 *     .contextWrite(ReactiveUserContext.write(userInfo))
 *
 * // 读取上下文
 * ReactiveUserContext.get()
 *     .flatMap(userInfo -> doSomething(userInfo))
 * </pre>
 */
public final class ReactiveUserContext {

    private static final String USER_INFO_KEY = "AIGC_USER_INFO";
    private static final String TENANT_ID_KEY = "AIGC_TENANT_ID";

    private ReactiveUserContext() {}

    /**
     * 将用户信息写入 Reactor Context
     */
    public static Context write(UserContext.UserInfo userInfo) {
        return Context.of(
                USER_INFO_KEY, userInfo,
                TENANT_ID_KEY, userInfo.getTenantId() != null ? userInfo.getTenantId() : 0L
        );
    }

    /**
     * 从 Reactor Context 读取用户信息
     */
    public static Mono<UserContext.UserInfo> get() {
        return Mono.deferContextual(ctx ->
                ctx.hasKey(USER_INFO_KEY)
                        ? Mono.just(ctx.get(USER_INFO_KEY))
                        : Mono.error(new IllegalStateException("用户上下文未设置"))
        );
    }

    /**
     * 从 Reactor Context 读取用户ID
     */
    public static Mono<Long> getUserId() {
        return get().map(UserContext.UserInfo::getUserId);
    }

    /**
     * 从 Reactor Context 读取租户ID
     */
    public static Mono<Long> getTenantId() {
        return Mono.deferContextual(ctx ->
                ctx.hasKey(TENANT_ID_KEY)
                        ? Mono.just(ctx.get(TENANT_ID_KEY))
                        : Mono.error(new IllegalStateException("租户上下文未设置"))
        );
    }
}
