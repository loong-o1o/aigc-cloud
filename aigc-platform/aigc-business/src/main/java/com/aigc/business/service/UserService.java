package com.aigc.business.service;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.exception.BizException;
import com.aigc.business.domain.User;
import com.aigc.business.dto.LoginRequest;
import com.aigc.business.dto.LoginResponse;
import com.aigc.business.dto.RegisterRequest;
import com.aigc.business.mapper.UserMapper;
import com.aigc.tools.jwt.JwtUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 用户服务
 *
 * <p>处理注册、登录、个人信息管理。
 * 使用 {@code Schedulers.boundedElastic()} 将阻塞的 MySQL 操作切换到独立线程池。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private static final int MAX_LOGIN_FAIL = 5;
    private static final int LOCK_MINUTES = 30;

    @Value("${aigc.jwt.secret:aigc-platform-default-secret-key-change-in-production}")
    private String jwtSecret;

    @Value("${aigc.jwt.expire-seconds:86400}")
    private long jwtExpireSeconds;

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    /**
     * 用户注册
     */
    public Mono<Void> register(RegisterRequest request) {
        return Mono.fromCallable(() -> {
            // 校验手机号或邮箱至少填一个
            if ((request.getPhone() == null || request.getPhone().isBlank())
                    && (request.getEmail() == null || request.getEmail().isBlank())) {
                throw new BizException(ErrorCode.PARAM_ERROR, "手机号或邮箱不能同时为空");
            }

            // 检查账号是否已存在
            if (request.getPhone() != null && !request.getPhone().isBlank()) {
                long count = userMapper.selectCount(
                        new LambdaQueryWrapper<User>().eq(User::getPhone, request.getPhone())
                                .eq(User::getDeleted, 0));
                if (count > 0) throw new BizException(ErrorCode.PARAM_ERROR, "该手机号已注册");
            }
            if (request.getEmail() != null && !request.getEmail().isBlank()) {
                long count = userMapper.selectCount(
                        new LambdaQueryWrapper<User>().eq(User::getEmail, request.getEmail())
                                .eq(User::getDeleted, 0));
                if (count > 0) throw new BizException(ErrorCode.PARAM_ERROR, "该邮箱已注册");
            }

            // 创建用户
            User user = new User();
            user.setPhone(request.getPhone());
            user.setEmail(request.getEmail());
            user.setUsername(request.getUsername());
            user.setPassword(passwordEncoder.encode(request.getPassword()));
            user.setStatus("ACTIVE");
            user.setTenantId(0L); // 默认租户
            user.setLoginFailCount(0);
            userMapper.insert(user);

            log.info("[UserService] User registered: username={}", request.getUsername());
            return null;
        }).subscribeOn(Schedulers.boundedElastic()).then();
    }

    /**
     * 用户登录
     */
    public Mono<LoginResponse> login(LoginRequest request) {
        return Mono.fromCallable(() -> {
            // 查询用户（手机号或邮箱）
            User user = userMapper.selectOne(
                    new LambdaQueryWrapper<User>()
                            .and(w -> w.eq(User::getPhone, request.getAccount())
                                    .or().eq(User::getEmail, request.getAccount()))
                            .eq(User::getDeleted, 0)
                            .last("LIMIT 1")
            );

            if (user == null) {
                throw new BizException(ErrorCode.PARAM_ERROR, "账号或密码错误");
            }

            // 检查账号状态
            if ("BANNED".equals(user.getStatus())) {
                throw new BizException(ErrorCode.USER_BANNED,
                        "账号已被封禁" + (user.getBanReason() != null ? "：" + user.getBanReason() : ""));
            }

            // 检查账号锁定
            if (user.getLockUntil() != null && user.getLockUntil().isAfter(LocalDateTime.now())) {
                throw new BizException(ErrorCode.PARAM_ERROR,
                        "密码错误次数过多，账号已锁定，请 " + LOCK_MINUTES + " 分钟后重试");
            }

            // 验证密码
            if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
                // 增加失败次数
                int failCount = (user.getLoginFailCount() != null ? user.getLoginFailCount() : 0) + 1;
                LambdaUpdateWrapper<User> updateWrapper = new LambdaUpdateWrapper<User>()
                        .eq(User::getId, user.getId())
                        .set(User::getLoginFailCount, failCount);
                if (failCount >= MAX_LOGIN_FAIL) {
                    updateWrapper.set(User::getLockUntil,
                            LocalDateTime.now().plusMinutes(LOCK_MINUTES));
                }
                userMapper.update(null, updateWrapper);
                throw new BizException(ErrorCode.PARAM_ERROR, "账号或密码错误");
            }

            // 登录成功：重置失败次数，更新最后登录时间
            userMapper.update(null, new LambdaUpdateWrapper<User>()
                    .eq(User::getId, user.getId())
                    .set(User::getLoginFailCount, 0)
                    .set(User::getLockUntil, null)
                    .set(User::getLastLoginTime, LocalDateTime.now()));

            // 生成 JWT Token
            Map<String, Object> claims = Map.of(
                    "userId", user.getId(),
                    "tenantId", user.getTenantId() != null ? user.getTenantId() : 0L,
                    "username", user.getUsername()
            );
            String token = JwtUtils.generateToken(claims, jwtSecret, jwtExpireSeconds);

            log.info("[UserService] User logged in: userId={}", user.getId());
            return LoginResponse.builder()
                    .token(token)
                    .expiresIn(jwtExpireSeconds)
                    .userId(user.getId())
                    .username(user.getUsername())
                    .avatarUrl(user.getAvatarUrl())
                    .build();
        }).subscribeOn(Schedulers.boundedElastic());
    }

    /**
     * 获取用户信息
     */
    public Mono<User> getProfile(Long userId) {
        return Mono.fromCallable(() -> {
            User user = userMapper.selectById(userId);
            if (user == null) throw new BizException(ErrorCode.USER_NOT_FOUND, "用户不存在");
            user.setPassword(null); // 不返回密码
            return user;
        }).subscribeOn(Schedulers.boundedElastic());
    }
}
