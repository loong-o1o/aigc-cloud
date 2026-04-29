package com.aigc.admin.service;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.exception.BizException;
import com.aigc.admin.domain.AdminUser;
import com.aigc.admin.mapper.AdminUserMapper;
import com.aigc.tools.jwt.JwtUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 管理员认证服务
 *
 * <p>使用独立的 JWT secret（与 C 端隔离），
 * 防止 C 端 Token 被用于访问管理后台。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminAuthService {

    @Value("${aigc.admin.jwt.secret:aigc-admin-secret-key-change-in-production}")
    private String adminJwtSecret;

    @Value("${aigc.admin.jwt.expire-seconds:28800}")
    private long jwtExpireSeconds; // 默认 8 小时

    private final AdminUserMapper adminUserMapper;
    private final PasswordEncoder passwordEncoder;

    /**
     * 管理员登录
     *
     * @return JWT Token
     */
    public String login(String account, String password, String clientIp) {
        AdminUser admin = adminUserMapper.selectOne(
                new LambdaQueryWrapper<AdminUser>()
                        .eq(AdminUser::getAccount, account)
                        .eq(AdminUser::getDeleted, 0)
        );

        if (admin == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "账号或密码错误");
        }

        if ("DISABLED".equals(admin.getStatus())) {
            throw new BizException(ErrorCode.FORBIDDEN, "账号已被禁用，请联系超级管理员");
        }

        if (!passwordEncoder.matches(password, admin.getPassword())) {
            throw new BizException(ErrorCode.UNAUTHORIZED, "账号或密码错误");
        }

        // 更新最后登录信息
        adminUserMapper.update(null, new LambdaUpdateWrapper<AdminUser>()
                .eq(AdminUser::getId, admin.getId())
                .set(AdminUser::getLastLoginTime, LocalDateTime.now())
                .set(AdminUser::getLastLoginIp, clientIp));

        // 生成管理员专用 JWT（使用独立 secret）
        Map<String, Object> claims = Map.of(
                "adminId", admin.getId(),
                "account", admin.getAccount(),
                "role", admin.getRole()
        );
        String token = JwtUtils.generateToken(claims, adminJwtSecret, jwtExpireSeconds);

        log.info("[AdminAuthService] Admin logged in: account={}, ip={}", account, clientIp);
        return token;
    }
}
