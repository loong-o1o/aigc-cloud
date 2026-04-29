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
import org.springframework.data.redis.connection.ReturnType;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 全局限流过滤器
 *
 * <p>优先级 -50，在 TraceId 过滤器之后、认证过滤器之前执行。
 *
 * <p>限流策略：
 * <ul>
 *   <li>已认证用户：按 userId 计数，默认 200 QPS</li>
 *   <li>未认证请求：按 IP 计数，默认 100 QPS</li>
 *   <li>创作接口（/api/v1/creation/**）：额外限制 50 QPS/用户</li>
 * </ul>
 *
 * <p>使用 Redis Lua 脚本保证 INCR + EXPIRE 的原子性，防止竞态条件。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitFilter implements GlobalFilter, Ordered {

    /** 过滤器优先级 */
    public static final int ORDER = -50;

    /** 限流 Redis Key 前缀 */
    private static final String RATE_LIMIT_USER_PREFIX = "rate_limit:user:";
    private static final String RATE_LIMIT_IP_PREFIX = "rate_limit:ip:";
    private static final String RATE_LIMIT_CREATION_PREFIX = "rate_limit:creation:";

    /** 创作接口路径前缀 */
    private static final String CREATION_PATH_PREFIX = "/api/v1/creation/";

    /**
     * Lua 脚本：原子性地执行 INCR + EXPIRE
     *
     * <p>逻辑：
     * <ol>
     *   <li>对 key 执行 INCR，获取当前计数</li>
     *   <li>若计数为 1（首次），设置过期时间（窗口时间）</li>
     *   <li>若计数超过限制，返回 0（拒绝）；否则返回 1（允许）</li>
     * </ol>
     *
     * <p>KEYS[1] = 限流 key，ARGV[1] = 限制数量，ARGV[2] = 窗口时间（秒）
     */
    private static final String RATE_LIMIT_LUA_SCRIPT =
            "local current = redis.call('INCR', KEYS[1])\n" +
            "if current == 1 then\n" +
            "    redis.call('EXPIRE', KEYS[1], ARGV[2])\n" +
            "end\n" +
            "if current > tonumber(ARGV[1]) then\n" +
            "    return 0\n" +
            "end\n" +
            "return 1";

    private final AigcGatewayProperties gatewayProperties;
    private final ReactiveStringRedisTemplate redisTemplate;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        String userId = exchange.getRequest().getHeaders().getFirst("X-User-Id");

        // 构建限流 Key
        String rateLimitKey = buildRateLimitKey(exchange, userId);
        int qpsLimit = determineQpsLimit(path, userId);
        int windowSeconds = gatewayProperties.getRateLimit().getWindowSeconds();

        return executeRateLimitScript(rateLimitKey, qpsLimit, windowSeconds)
                .flatMap(result -> {
                    if (result == null || result == 0L) {
                        log.warn("[RateLimitFilter] Rate limit exceeded. key={}, limit={}", rateLimitKey, qpsLimit);
                        return ResponseUtils.writeErrorResponse(
                                exchange,
                                HttpStatus.TOO_MANY_REQUESTS,
                                Result.fail(ErrorCode.TOO_MANY_REQUESTS)
                        );
                    }

                    // 创作接口额外限流
                    if (path.startsWith(CREATION_PATH_PREFIX) && userId != null) {
                        return checkCreationRateLimit(exchange, chain, userId);
                    }

                    return chain.filter(exchange);
                })
                .onErrorResume(e -> {
                    // Redis 异常时放行，避免限流故障影响正常请求
                    log.error("[RateLimitFilter] Redis error, bypassing rate limit: {}", e.getMessage());
                    return chain.filter(exchange);
                });
    }

    /**
     * 执行限流 Lua 脚本
     *
     * <p>使用 ReactiveRedisConnection 的 eval 方法执行 Lua 脚本，
     * 避免 ReactiveStringRedisTemplate.execute() 的类型兼容问题。
     *
     * @param key 限流 key
     * @param limit 限制数量
     * @param windowSeconds 窗口时间（秒）
     * @return 1 表示允许，0 表示拒绝
     */
    private Mono<Long> executeRateLimitScript(String key, int limit, int windowSeconds) {
        byte[] scriptBytes = RATE_LIMIT_LUA_SCRIPT.getBytes(StandardCharsets.UTF_8);
        ByteBuffer scriptBuffer = ByteBuffer.wrap(scriptBytes);

        List<ByteBuffer> keys = List.of(ByteBuffer.wrap(key.getBytes(StandardCharsets.UTF_8)));
        List<ByteBuffer> args = List.of(
                ByteBuffer.wrap(String.valueOf(limit).getBytes(StandardCharsets.UTF_8)),
                ByteBuffer.wrap(String.valueOf(windowSeconds).getBytes(StandardCharsets.UTF_8))
        );

        return redisTemplate.getConnectionFactory()
                .getReactiveConnection()
                .scriptingCommands()
                .eval(scriptBuffer, ReturnType.INTEGER, keys.size(), 
                        concatBuffers(keys, args).toArray(new ByteBuffer[0]))
                .next()
                .map(result -> (Long) result);
    }

    /**
     * 合并 keys 和 args 列表
     */
    private List<ByteBuffer> concatBuffers(List<ByteBuffer> keys, List<ByteBuffer> args) {
        java.util.ArrayList<ByteBuffer> result = new java.util.ArrayList<>(keys.size() + args.size());
        result.addAll(keys);
        result.addAll(args);
        return result;
    }

    @Override
    public int getOrder() {
        return ORDER;
    }

    /**
     * 对创作接口进行额外的 QPS 限制
     */
    private Mono<Void> checkCreationRateLimit(ServerWebExchange exchange, GatewayFilterChain chain, String userId) {
        String creationKey = RATE_LIMIT_CREATION_PREFIX + userId;
        int creationQps = gatewayProperties.getRateLimit().getCreationQps();
        int windowSeconds = gatewayProperties.getRateLimit().getWindowSeconds();

        return executeRateLimitScript(creationKey, creationQps, windowSeconds)
                .flatMap(result -> {
                    if (result == null || result == 0L) {
                        log.warn("[RateLimitFilter] Creation rate limit exceeded. userId={}, limit={}", userId, creationQps);
                        return ResponseUtils.writeErrorResponse(
                                exchange,
                                HttpStatus.TOO_MANY_REQUESTS,
                                Result.fail(ErrorCode.TOO_MANY_REQUESTS)
                        );
                    }
                    return chain.filter(exchange);
                });
    }

    /**
     * 构建限流 Key
     *
     * <p>已认证用户按 userId 限流，未认证请求按 IP 限流。
     */
    private String buildRateLimitKey(ServerWebExchange exchange, String userId) {
        if (userId != null && !userId.isBlank()) {
            return RATE_LIMIT_USER_PREFIX + userId;
        }
        return RATE_LIMIT_IP_PREFIX + getClientIp(exchange);
    }

    /**
     * 根据路径和用户状态确定 QPS 限制
     */
    private int determineQpsLimit(String path, String userId) {
        if (userId != null && !userId.isBlank()) {
            return gatewayProperties.getRateLimit().getUserQps();
        }
        return gatewayProperties.getRateLimit().getDefaultQps();
    }

    /**
     * 获取客户端 IP
     */
    private String getClientIp(ServerWebExchange exchange) {
        List<String> forwardedFor = exchange.getRequest().getHeaders().get("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isEmpty()) {
            String firstIp = forwardedFor.get(0);
            if (firstIp != null && !firstIp.isBlank()) {
                return firstIp.split(",")[0].trim();
            }
        }
        InetSocketAddress remoteAddress = exchange.getRequest().getRemoteAddress();
        return remoteAddress != null ? remoteAddress.getAddress().getHostAddress() : "unknown";
    }
}
