package com.aigc.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * AIGC 网关配置属性
 *
 * <p>支持通过 Nacos Config 动态刷新（{@link RefreshScope}），
 * 无需重启即可更新限流参数、JWT 白名单等配置。
 *
 * <p>注意：类名使用 AigcGatewayProperties 避免与 Spring Cloud Gateway
 * 内置的 GatewayProperties 冲突。
 */
@Data
@Component
@RefreshScope
@ConfigurationProperties(prefix = "gateway")
public class AigcGatewayProperties {

    /** JWT 相关配置 */
    private Jwt jwt = new Jwt();

    /** 限流相关配置 */
    private RateLimit rateLimit = new RateLimit();

    /** 黑名单相关配置 */
    private Blacklist blacklist = new Blacklist();

    @Data
    public static class Jwt {
        /** JWT 签名密钥（从环境变量注入） */
        private String secret = "aigc-platform-default-secret-key-change-in-production";

        /**
         * 白名单路径列表（不需要 JWT 认证的路径）
         * 支持 Ant 风格通配符，如 /actuator/**
         */
        private List<String> whiteList = List.of(
                "/api/v1/user/login",
                "/api/v1/user/register",
                "/actuator/**",
                "/admin/api/v1/auth/login"
        );
    }

    @Data
    public static class RateLimit {
        /** 默认 QPS 限制（按 IP，未认证请求） */
        private int defaultQps = 100;

        /** 已认证用户 QPS 限制 */
        private int userQps = 200;

        /** 创作接口 QPS 限制（/api/v1/creation/**） */
        private int creationQps = 50;

        /** 限流窗口时间（秒） */
        private int windowSeconds = 1;
    }

    @Data
    public static class Blacklist {
        /** Redis 中存储黑名单 IP 的 Set Key */
        private String redisKey = "blacklist:ip";
    }
}
