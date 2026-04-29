package com.aigc.business.controller;

import com.aigc.base.result.Result;
import com.aigc.business.domain.User;
import com.aigc.business.dto.LoginRequest;
import com.aigc.business.dto.LoginResponse;
import com.aigc.business.dto.RegisterRequest;
import com.aigc.business.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

/**
 * 用户 Controller
 */
@RestController
@RequestMapping("/api/v1/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /** 注册 */
    @PostMapping("/register")
    public Mono<Result<Void>> register(@Valid @RequestBody RegisterRequest request) {
        return userService.register(request).thenReturn(Result.success(null));
    }

    /** 登录 */
    @PostMapping("/login")
    public Mono<Result<LoginResponse>> login(@Valid @RequestBody LoginRequest request) {
        return userService.login(request).map(Result::success);
    }

    /** 获取个人信息 */
    @GetMapping("/profile")
    public Mono<Result<User>> getProfile(
            @RequestHeader(value = "X-User-Id") Long userId) {
        return userService.getProfile(userId).map(Result::success);
    }
}
