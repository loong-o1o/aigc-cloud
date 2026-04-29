package com.aigc.admin.controller;

import com.aigc.base.result.Result;
import com.aigc.admin.service.AdminAuthService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 管理员认证 Controller
 */
@RestController
@RequestMapping("/admin/api/v1/auth")
@RequiredArgsConstructor
public class AdminAuthController {

    private final AdminAuthService adminAuthService;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(
            @RequestBody Map<String, String> request,
            HttpServletRequest httpRequest) {

        String token = adminAuthService.login(
                request.get("account"),
                request.get("password"),
                httpRequest.getRemoteAddr()
        );

        return Result.success(Map.of("token", token, "expiresIn", 28800));
    }
}
