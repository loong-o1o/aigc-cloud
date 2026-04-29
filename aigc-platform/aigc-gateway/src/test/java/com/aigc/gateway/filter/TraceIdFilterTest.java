package com.aigc.gateway.filter;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * TraceIdFilter 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TraceIdFilter - TraceId注入过滤器测试")
class TraceIdFilterTest {

    @Mock
    private GatewayFilterChain filterChain;

    private TraceIdFilter traceIdFilter;

    @BeforeEach
    void setUp() {
        traceIdFilter = new TraceIdFilter();
        when(filterChain.filter(any())).thenReturn(Mono.empty());
    }

    @Test
    @DisplayName("无 TraceId 时应自动生成并注入响应 Header")
    void shouldGenerateTraceIdWhenMissing() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/test")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        StepVerifier.create(traceIdFilter.filter(exchange, filterChain))
                .verifyComplete();

        // 验证响应 Header 中包含 X-Trace-Id
        String traceId = exchange.getResponse().getHeaders().getFirst(TraceIdFilter.TRACE_ID_HEADER);
        assertThat(traceId).isNotNull().hasSize(32); // UUID 去掉连字符后 32 位
    }

    @Test
    @DisplayName("已有 TraceId 时应透传，不重新生成")
    void shouldPassThroughExistingTraceId() {
        String existingTraceId = "abc123def456abc123def456abc12345";

        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/test")
                .header(TraceIdFilter.TRACE_ID_HEADER, existingTraceId)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        StepVerifier.create(traceIdFilter.filter(exchange, filterChain))
                .verifyComplete();

        // 验证响应 Header 中的 TraceId 与请求中一致
        String responseTraceId = exchange.getResponse().getHeaders().getFirst(TraceIdFilter.TRACE_ID_HEADER);
        assertThat(responseTraceId).isEqualTo(existingTraceId);
    }

    @Test
    @DisplayName("生成的 TraceId 应为 32 位十六进制字符串")
    void generatedTraceIdShouldBe32HexChars() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/test")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        StepVerifier.create(traceIdFilter.filter(exchange, filterChain))
                .verifyComplete();

        String traceId = exchange.getResponse().getHeaders().getFirst(TraceIdFilter.TRACE_ID_HEADER);
        assertThat(traceId)
                .isNotNull()
                .hasSize(32)
                .matches("[0-9a-f]{32}");
    }
}
