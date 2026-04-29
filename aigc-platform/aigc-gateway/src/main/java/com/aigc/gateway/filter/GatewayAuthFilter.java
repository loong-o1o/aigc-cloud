package com.aigc.gateway.filter;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.result.Result;
import com.aigc.gateway.config.AigcGatewayProperties;
import com.aigc.gateway.util.ResponseUtils;
import com.aigc.tools.jwt.JwtUtils;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * JWT 认证全局过滤器
 *
 * <p>优先级 0，在限流过滤器之后执行。
 *
 * <p>处理流程：
 * <ol>
 *   <li>检查请求路径是否在白名单，命中则直接放行</li>
 *   <li>提取 Authorization Header 中的 Bearer Token</li>
 *   <li>使用 JwtUtils 验证 Token 签名和有效期</li>
 *   <li>从 Claims 中提取 userId、tenantId、username</li>
 *   <li>将用户信息注入下游请求 Header</li>
 * </ol>
 *
 * <p>下游服务通过以下 Header 获取用户身份（无需重复解析 JWT）：
 * <ul>
 *   <li>{@code X-User-Id}：用户 ID</li>
 *   <li>{@code X-Tenant-Id}：租户 ID</li>
 *   <li>{@code X-Username}：用户名</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class GatewayAuthFilter implements GlobalFilter, Ordered {

    /** 过滤器优先级 */
    public static final int ORDER = 0;

    /** Bearer Token 前缀 */
    private static final String BEARER_PREFIX = "Bearer ";

    /** 注入下游的 Header 名称 */
    public static final String HEADER_USER_ID = "X-User-Id";
    public static final String HEADER_TENANT_ID = "X-Tenant-Id";
    public static final String HEADER_USERNAME = "X-Username";

    /** JWT Claims 中的字段名 */
    private static final String CLAIM_USER_ID = "userId";
    private static final String CLAIM_TENANT_ID = "tenantId";
    private static final String CLAIM_USERNAME = "username";

    private final AigcGatewayProperties gatewayProperties;
    private final AntPathMatcher antPathMatcher = new AntPathMatcher();

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();

        // 1. 白名单路径直接放行
        if (isWhitelisted(path)) {
            log.debug("[GatewayAuthFilter] Whitelisted path, bypassing auth: {}", path);
            return chain.filter(exchange);
        }

        // 2. 提取 Authorization Header
        String authHeader = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            log.warn("[GatewayAuthFilter] Missing or invalid Authorization header. path={}", path);
            return ResponseUtils.writeErrorResponse(
                    exchange,
                    HttpStatus.UNAUTHORIZED,
                    Result.fail(ErrorCode.UNAUTHORIZED)
            );
        }

        // 3. 提取 Token
        String token = authHeader.substring(BEARER_PREFIX.length());

        // 4. 验证 Token
        Claims claims;
        try {
            String jwtSecret = gatewayProperties.getJwt().getSecret();
            if (JwtUtils.isExpired(token, jwtSecret)) {
                log.warn("[GatewayAuthFilter] Token expired. path={}", path);
                return ResponseUtils.writeErrorResponse(
                        exchange,
                        HttpStatus.UNAUTHORIZED,
                        Result.fail(ErrorCode.UNAUTHORIZED)
                );
            }
            claims = JwtUtils.parseToken(token, jwtSecret);
        } catch (Exception e) {
            log.warn("[GatewayAuthFilter] Token validation failed. path={}, error={}", path, e.getMessage());
            return ResponseUtils.writeErrorResponse(
                    exchange,
                    HttpStatus.UNAUTHORIZED,
                    Result.fail(ErrorCode.UNAUTHORIZED)
            );
        }

        // 5. 提取用户信息
        String userId = String.valueOf(claims.get(CLAIM_USER_ID));
        String tenantId = String.valueOf(claims.get(CLAIM_TENANT_ID));
        String username = String.valueOf(claims.get(CLAIM_USERNAME));

        // 6. 注入用户信息到下游请求 Header
        ServerHttpRequest mutatedRequest = exchange.getRequest()
                .mutate()
                .header(HEADER_USER_ID, userId)
                .header(HEADER_TENANT_ID, tenantId)
                .header(HEADER_USERNAME, username)
                // 移除原始 Authorization Header，防止下游服务误用
                // 下游服务应通过 X-User-Id 等 Header 获取用户信息
                .build();

        log.debug("[GatewayAuthFilter] Auth passed. userId={}, path={}", userId, path);
        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    @Override
    public int getOrder() {
        return ORDER;
    }

    /**
     * 检查路径是否在白名单中
     *
     * <p>支持 Ant 风格通配符，如 {@code /actuator/**}
     */
    private boolean isWhitelisted(String path) {
        List<String> whiteList = gatewayProperties.getJwt().getWhiteList();
        return whiteList.stream().anyMatch(pattern -> antPathMatcher.match(pattern, path));
    }
}
