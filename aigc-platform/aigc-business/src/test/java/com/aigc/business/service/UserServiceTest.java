package com.aigc.business.service;

import com.aigc.base.exception.BizException;
import com.aigc.business.domain.User;
import com.aigc.business.dto.LoginRequest;
import com.aigc.business.dto.LoginResponse;
import com.aigc.business.dto.RegisterRequest;
import com.aigc.business.mapper.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * UserService 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("UserService - 用户服务测试")
class UserServiceTest {

    @Mock
    private UserMapper userMapper;

    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userMapper, passwordEncoder);
        ReflectionTestUtils.setField(userService, "jwtSecret",
                "test-secret-key-for-unit-testing-must-be-long-enough");
        ReflectionTestUtils.setField(userService, "jwtExpireSeconds", 86400L);
    }

    @Test
    @DisplayName("注册时手机号和邮箱都为空应抛出异常")
    void shouldThrowWhenBothPhoneAndEmailEmpty() {
        RegisterRequest request = new RegisterRequest();
        request.setUsername("testuser");
        request.setPassword("password123");

        StepVerifier.create(userService.register(request))
                .expectError(BizException.class)
                .verify();
    }

    @Test
    @DisplayName("注册成功应调用 userMapper.insert")
    void shouldCallInsertOnSuccessfulRegister() {
        RegisterRequest request = new RegisterRequest();
        request.setPhone("13800138000");
        request.setUsername("testuser");
        request.setPassword("password123");

        when(userMapper.selectCount(any())).thenReturn(0L);
        when(userMapper.insert(any(User.class))).thenReturn(1);

        StepVerifier.create(userService.register(request))
                .verifyComplete();

        verify(userMapper).insert(any(User.class));
    }

    @Test
    @DisplayName("登录时账号不存在应抛出异常")
    void shouldThrowWhenUserNotFound() {
        LoginRequest request = new LoginRequest();
        request.setAccount("notexist@test.com");
        request.setPassword("password123");

        when(userMapper.selectOne(any())).thenReturn(null);

        StepVerifier.create(userService.login(request))
                .expectError(BizException.class)
                .verify();
    }

    @Test
    @DisplayName("登录成功应返回 JWT Token")
    void shouldReturnTokenOnSuccessfulLogin() {
        LoginRequest request = new LoginRequest();
        request.setAccount("13800138000");
        request.setPassword("password123");

        User user = new User();
        user.setId(1L);
        user.setPhone("13800138000");
        user.setUsername("testuser");
        user.setPassword(passwordEncoder.encode("password123"));
        user.setStatus("ACTIVE");
        user.setTenantId(0L);
        user.setLoginFailCount(0);

        when(userMapper.selectOne(any())).thenReturn(user);
        when(userMapper.update(any(), any())).thenReturn(1);

        StepVerifier.create(userService.login(request))
                .assertNext(response -> {
                    assertThat(response).isNotNull();
                    assertThat(response.getToken()).isNotBlank();
                    assertThat(response.getUserId()).isEqualTo(1L);
                    assertThat(response.getUsername()).isEqualTo("testuser");
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("封禁用户登录应抛出异常")
    void shouldThrowWhenUserBanned() {
        LoginRequest request = new LoginRequest();
        request.setAccount("banned@test.com");
        request.setPassword("password123");

        User user = new User();
        user.setId(2L);
        user.setEmail("banned@test.com");
        user.setPassword(passwordEncoder.encode("password123"));
        user.setStatus("BANNED");
        user.setBanReason("违规操作");

        when(userMapper.selectOne(any())).thenReturn(user);

        StepVerifier.create(userService.login(request))
                .expectErrorMatches(e -> e instanceof BizException
                        && e.getMessage().contains("封禁"))
                .verify();
    }
}
