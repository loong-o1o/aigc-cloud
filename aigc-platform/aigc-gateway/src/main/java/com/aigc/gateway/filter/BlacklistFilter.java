package com.aigc.gateway.filter;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.result.Result;
import com.aigc.gateway.config.AigcGatewayProperties;
import com.aigc.gateway.util.ResponseUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.util.List;

/**
 * IP 黑名单过滤器
 *
 * <p>优先级最高（-200），在所有其他过滤器之前执行。
 * 从 Redis Set 中查询 IP 是否在黑名单，命中则直接返回 403。
 *
 * <p>黑名单由 aigc-admin 服务维护，通过 Redis SADD/SREM 命令管理。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BlacklistFilter implements GlobalFilter, Ordered {

    /** 过滤器优先级：最高，最先执行 */
    public static final int ORDER = -200;

    private final AigcGatewayProperties gatewayProperties;
    private final ReactiveStringRedisTemplate redisTemplate;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String clientIp = getClientIp(exchange);

        if (clientIp == null) {
            return chain.filter(exchange);
        }

        String blacklistKey = gatewayProperties.getBlacklist().getRedisKey();

        return redisTemplate.opsForSet()
                .isMember(blacklistKey, clientIp)
                .flatMap(isMember -> {
                    if (Boolean.TRUE.equals(isMember)) {
                        log.warn("[BlacklistFilter] IP blocked: {}", clientIp);
                        return ResponseUtils.writeErrorResponse(
                                exchange,
                                HttpStatus.FORBIDDEN,
                                Result.fail(ErrorCode.FORBIDDEN)
                        );
                    }
                    return chain.filter(exchange);
                })
                .onErrorResume(e -> {
                    // Redis 异常时放行，避免黑名单检查故障影响正常请求
                    log.error("[BlacklistFilter] Redis error, bypassing blacklist check: {}", e.getMessage());
                    return chain.filter(exchange);
                });
    }

    @Override
    public int getOrder() {
        return ORDER;
    }

    /**
     * 获取客户端真实 IP
     *
     * <p>优先从 X-Forwarded-For Header 获取（经过代理时），
     * 其次使用 RemoteAddress。
     */
    private String getClientIp(ServerWebExchange exchange) {
        List<String> forwardedFor = exchange.getRequest().getHeaders().get("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isEmpty()) {
            // X-Forwarded-For 可能包含多个 IP，取第一个（最原始的客户端 IP）
            String firstIp = forwardedFor.get(0);
            if (firstIp != null && !firstIp.isBlank()) {
                return firstIp.split(",")[0].trim();
            }
        }

        InetSocketAddress remoteAddress = exchange.getRequest().getRemoteAddress();
        if (remoteAddress != null) {
            return remoteAddress.getAddress().getHostAddress();
        }

        return null;
    }
}
