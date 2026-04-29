package com.aigc.gateway.filter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * TraceId 注入过滤器
 *
 * <p>优先级 -100，在黑名单过滤器之后、限流过滤器之前执行。
 *
 * <p>职责：
 * <ul>
 *   <li>若请求已携带 X-Trace-Id，则透传（支持上游系统传递链路 ID）</li>
 *   <li>若请求未携带，则生成新的 TraceId（32位十六进制）</li>
 *   <li>将 TraceId 注入下游请求 Header 和响应 Header</li>
 * </ul>
 */
@Slf4j
@Component
public class TraceIdFilter implements GlobalFilter, Ordered {

    /** 过滤器优先级 */
    public static final int ORDER = -100;

    /** TraceId Header 名称 */
    public static final String TRACE_ID_HEADER = "X-Trace-Id";

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String traceId = exchange.getRequest().getHeaders().getFirst(TRACE_ID_HEADER);

        // 若上游未传递 TraceId，则生成新的
        if (traceId == null || traceId.isBlank()) {
            traceId = generateTraceId();
        }

        final String finalTraceId = traceId;

        // 注入到下游请求 Header
        ServerHttpRequest mutatedRequest = exchange.getRequest()
                .mutate()
                .header(TRACE_ID_HEADER, finalTraceId)
                .build();

        // 注入到响应 Header（方便客户端排查问题）
        ServerHttpResponse response = exchange.getResponse();
        response.getHeaders().add(TRACE_ID_HEADER, finalTraceId);

        return chain.filter(exchange.mutate().request(mutatedRequest).build());
    }

    @Override
    public int getOrder() {
        return ORDER;
    }

    /**
     * 生成 32 位十六进制 TraceId（去掉 UUID 中的连字符）
     */
    private String generateTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }
}
