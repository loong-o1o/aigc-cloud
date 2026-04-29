package com.aigc.tools.jwt;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

/**
 * JWT 工具类
 * <p>
 * 基于 JJWT 0.12.x，使用 HMAC-SHA256 签名算法。
 */
@Slf4j
public final class JwtUtils {

    private JwtUtils() {}

    /**
     * 生成 JWT Token
     *
     * @param claims        载荷（自定义字段）
     * @param secret        签名密钥（至少32字节）
     * @param expireSeconds 过期时间（秒）
     * @return JWT Token 字符串
     */
    public static String generateToken(Map<String, Object> claims, String secret, long expireSeconds) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        long now = System.currentTimeMillis();

        return Jwts.builder()
                .claims(claims)
                .issuedAt(new Date(now))
                .expiration(new Date(now + expireSeconds * 1000))
                .signWith(key)
                .compact();
    }

    /**
     * 解析 JWT Token，返回载荷
     *
     * @param token  JWT Token
     * @param secret 签名密钥
     * @return Claims 载荷
     * @throws JwtException Token 无效或已过期
     */
    public static Claims parseToken(String token, String secret) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * 判断 Token 是否已过期
     *
     * @param token  JWT Token
     * @param secret 签名密钥
     * @return true=已过期或无效
     */
    public static boolean isExpired(String token, String secret) {
        try {
            Claims claims = parseToken(token, secret);
            return claims.getExpiration().before(new Date());
        } catch (ExpiredJwtException e) {
            return true;
        } catch (JwtException e) {
            log.warn("JWT解析失败: {}", e.getMessage());
            return true;
        }
    }

    /**
     * 从 Token 中提取指定字段（不验证签名，仅解析载荷）
     *
     * @param token     JWT Token
     * @param claimKey  字段名
     * @param claimType 字段类型
     */
    public static <T> T getClaim(String token, String secret, String claimKey, Class<T> claimType) {
        Claims claims = parseToken(token, secret);
        return claims.get(claimKey, claimType);
    }
}
