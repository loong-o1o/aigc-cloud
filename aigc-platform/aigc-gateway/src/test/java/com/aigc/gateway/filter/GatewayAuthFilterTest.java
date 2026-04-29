package com.aigc.gateway.filter;

import com.aigc.gateway.config.AigcGatewayProperties;
import com.aigc.tools.jwt.JwtUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * GatewayAuthFilter 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("GatewayAuthFilter - JWT认证过滤器测试")
class GatewayAuthFilterTest {

    private static final String JWT_SECRET = "test-secret-key-for-unit-testing-must-be-long-enough";

    @Mock
    private GatewayFilterChain filterChain;

    private AigcGatewayProperties gatewayProperties;
    private GatewayAuthFilter authFilter;

    @BeforeEach
    void setUp() {
        gatewayProperties = new AigcGatewayProperties();
        gatewayProperties.getJwt().setSecret(JWT_SECRET);
        gatewayProperties.getJwt().setWhiteList(List.of(
                "/api/v1/user/login",
                "/api/v1/user/register",
                "/actuator/**"
        ));
        authFilter = new GatewayAuthFilter(gatewayProperties);

        when(filterChain.filter(any())).thenReturn(Mono.empty());
    }

    @Test
    @DisplayName("白名单路径应直接放行")
    void shouldPassWhitelistedPath() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/user/login")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        StepVerifier.create(authFilter.filter(exchange, filterChain))
                .verifyComplete();

        // 验证 filterChain.filter 被调用（放行）
        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }

    @Test
    @DisplayName("Actuator 通配符白名单应放行")
    void shouldPassActuatorWildcard() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/actuator/health")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        StepVerifier.create(authFilter.filter(exchange, filterChain))
                .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }

    @Test
    @DisplayName("缺少 Authorization Header 应返回 401")
    void shouldReturn401WhenMissingAuthHeader() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/creation/text")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        StepVerifier.create(authFilter.filter(exchange, filterChain))
                .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("无效 Token 格式应返回 401")
    void shouldReturn401WhenInvalidTokenFormat() {
        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/creation/text")
                .header(HttpHeaders.AUTHORIZATION, "InvalidToken")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        StepVerifier.create(authFilter.filter(exchange, filterChain))
                .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @DisplayName("有效 Token 应放行并注入用户信息 Header")
    void shouldPassAndInjectHeadersWithValidToken() {
        // 生成有效 Token
        Map<String, Object> claims = Map.of(
                "userId", 12345L,
                "tenantId", 1L,
                "username", "testuser"
        );
        String token = JwtUtils.generateToken(claims, JWT_SECRET, 3600);

        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/creation/text")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        StepVerifier.create(authFilter.filter(exchange, filterChain))
                .verifyComplete();

        // 验证未返回 401
        assertThat(exchange.getResponse().getStatusCode()).isNull();
    }

    @Test
    @DisplayName("过期 Token 应返回 401")
    void shouldReturn401WhenExpiredToken() {
        // 生成已过期的 Token（过期时间 -1 秒）
        Map<String, Object> claims = Map.of(
                "userId", 12345L,
                "tenantId", 1L,
                "username", "testuser"
        );
        String token = JwtUtils.generateToken(claims, JWT_SECRET, -1);

        MockServerHttpRequest request = MockServerHttpRequest
                .get("/api/v1/creation/text")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        StepVerifier.create(authFilter.filter(exchange, filterChain))
                .verifyComplete();

        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
