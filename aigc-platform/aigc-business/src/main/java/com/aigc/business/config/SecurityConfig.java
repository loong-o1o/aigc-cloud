package com.aigc.business.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Spring Security 配置
 *
 * <p>aigc-business 的认证由网关层（aigc-gateway）完成 JWT 验证，
 * 网关将用户信息注入 Header（X-User-Id、X-Tenant-Id、X-Username）。
 *
 * <p>因此本服务关闭 Spring Security 的默认认证，
 * 通过自定义过滤器从 Header 中提取用户信息注入 ReactiveUserContext。
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                // 禁用 CSRF（无状态 REST API）
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                // 禁用默认 HTTP Basic 认证
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                // 禁用默认表单登录
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                // 所有请求放行（认证由网关完成）
                .authorizeExchange(exchanges -> exchanges.anyExchange().permitAll())
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
