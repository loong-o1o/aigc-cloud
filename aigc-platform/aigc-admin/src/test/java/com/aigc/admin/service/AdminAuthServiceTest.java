package com.aigc.admin.service;

import com.aigc.base.exception.BizException;
import com.aigc.admin.domain.AdminUser;
import com.aigc.admin.mapper.AdminUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * AdminAuthService 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("AdminAuthService - 管理员认证服务测试")
class AdminAuthServiceTest {

    @Mock
    private AdminUserMapper adminUserMapper;

    private AdminAuthService adminAuthService;
    private BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        adminAuthService = new AdminAuthService(adminUserMapper, passwordEncoder);
        ReflectionTestUtils.setField(adminAuthService, "adminJwtSecret",
                "test-admin-secret-key-for-unit-testing-must-be-long-enough");
        ReflectionTestUtils.setField(adminAuthService, "jwtExpireSeconds", 28800L);
    }

    @Test
    @DisplayName("账号不存在应抛出 BizException")
    void shouldThrowWhenAdminNotFound() {
        when(adminUserMapper.selectOne(any())).thenReturn(null);

        assertThatThrownBy(() -> adminAuthService.login("notexist", "password", "127.0.0.1"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("账号或密码错误");
    }

    @Test
    @DisplayName("账号被禁用应抛出 BizException")
    void shouldThrowWhenAdminDisabled() {
        AdminUser admin = new AdminUser();
        admin.setId(1L);
        admin.setAccount("admin");
        admin.setPassword(passwordEncoder.encode("password123"));
        admin.setStatus("DISABLED");

        when(adminUserMapper.selectOne(any())).thenReturn(admin);

        assertThatThrownBy(() -> adminAuthService.login("admin", "password123", "127.0.0.1"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("禁用");
    }

    @Test
    @DisplayName("密码错误应抛出 BizException")
    void shouldThrowWhenPasswordWrong() {
        AdminUser admin = new AdminUser();
        admin.setId(1L);
        admin.setAccount("admin");
        admin.setPassword(passwordEncoder.encode("correctPassword"));
        admin.setStatus("ACTIVE");

        when(adminUserMapper.selectOne(any())).thenReturn(admin);

        assertThatThrownBy(() -> adminAuthService.login("admin", "wrongPassword", "127.0.0.1"))
                .isInstanceOf(BizException.class)
                .hasMessageContaining("账号或密码错误");
    }

    @Test
    @DisplayName("登录成功应返回非空 JWT Token")
    void shouldReturnTokenOnSuccess() {
        AdminUser admin = new AdminUser();
        admin.setId(1L);
        admin.setAccount("admin");
        admin.setPassword(passwordEncoder.encode("Admin@123456"));
        admin.setStatus("ACTIVE");
        admin.setRole("ADMIN");

        when(adminUserMapper.selectOne(any())).thenReturn(admin);
        when(adminUserMapper.update(any(), any())).thenReturn(1);

        String token = adminAuthService.login("admin", "Admin@123456", "127.0.0.1");

        assertThat(token).isNotBlank();
        // JWT 格式：三段 Base64 用 . 分隔
        assertThat(token.split("\\.")).hasSize(3);
    }
}
