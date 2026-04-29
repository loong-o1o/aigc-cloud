package com.aigc.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * 全局跨域（CORS）配置
 *
 * <p>在网关层统一处理跨域，下游服务无需重复配置。
 *
 * <p>注意：生产环境应将 allowedOriginPatterns 限制为具体的前端域名，
 * 避免使用通配符 "*"。
 */
@Configuration
public class CorsConfig {

    @Bean
    public CorsWebFilter corsWebFilter() {
        CorsConfiguration config = new CorsConfiguration();

        // 允许的来源（生产环境应替换为具体域名，如 https://app.aigc.com）
        config.setAllowedOriginPatterns(List.of("*"));

        // 允许的 HTTP 方法
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH", "HEAD"));

        // 允许的请求头
        config.setAllowedHeaders(List.of("*"));

        // 允许携带 Cookie（跨域请求携带认证信息）
        config.setAllowCredentials(true);

        // 预检请求缓存时间（秒），减少 OPTIONS 请求次数
        config.setMaxAge(3600L);

        // 暴露给前端的响应头（如 X-Trace-Id 方便排查问题）
        config.setExposedHeaders(List.of("X-Trace-Id", "Content-Disposition"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        return new CorsWebFilter(source);
    }
}
