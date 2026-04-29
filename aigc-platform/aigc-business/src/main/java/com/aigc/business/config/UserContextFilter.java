package com.aigc.business.config;

import com.aigc.base.context.ReactiveUserContext;
import com.aigc.base.context.UserContext;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * 用户上下文注入过滤器
 *
 * <p>从网关注入的 Header 中提取用户信息，
 * 写入 Reactor Context，供下游 Service 层使用。
 */
@Slf4j
@Component
public class UserContextFilter implements WebFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String userIdStr = exchange.getRequest().getHeaders().getFirst("X-User-Id");
        String tenantIdStr = exchange.getRequest().getHeaders().getFirst("X-Tenant-Id");
        String username = exchange.getRequest().getHeaders().getFirst("X-Username");

        if (userIdStr != null && !userIdStr.isBlank()) {
            try {
                UserContext.UserInfo userInfo = UserContext.UserInfo.builder()
                        .userId(Long.parseLong(userIdStr))
                        .tenantId(tenantIdStr != null && !tenantIdStr.isBlank() 
                                ? Long.parseLong(tenantIdStr) : null)
                        .username(username)
                        .roles(List.of("USER"))
                        .build();

                return chain.filter(exchange)
                        .contextWrite(ReactiveUserContext.write(userInfo));
            } catch (NumberFormatException e) {
                log.warn("[UserContextFilter] Invalid user id header: {}", userIdStr);
            }
        }

        return chain.filter(exchange);
    }
}
