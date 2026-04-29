package com.aigc.admin.security;

import com.aigc.tools.jwt.JwtUtils;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * 管理员 JWT 过滤器
 *
 * <p>验证管理员 Token（使用独立的 admin JWT secret，与 C 端隔离）。
 */
@Slf4j
@Component
public class AdminJwtFilter extends OncePerRequestFilter {

    @Value("${aigc.admin.jwt.secret:aigc-admin-secret-key-change-in-production}")
    private String adminJwtSecret;

    private static final String BEARER_PREFIX = "Bearer ";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                     FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith(BEARER_PREFIX)) {
            String token = authHeader.substring(BEARER_PREFIX.length());
            try {
                if (!JwtUtils.isExpired(token, adminJwtSecret)) {
                    Claims claims = JwtUtils.parseToken(token, adminJwtSecret);
                    String adminId = String.valueOf(claims.get("adminId"));
                    String role = String.valueOf(claims.getOrDefault("role", "ADMIN"));

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(
                                    adminId, null,
                                    List.of(new SimpleGrantedAuthority("ROLE_" + role))
                            );
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (Exception e) {
                log.warn("[AdminJwtFilter] Invalid admin token: {}", e.getMessage());
            }
        }

        filterChain.doFilter(request, response);
    }
}
