package com.aigc.admin.controller;

import com.aigc.base.result.PageResult;
import com.aigc.base.result.Result;
import com.aigc.admin.annotation.AdminLog;
import com.aigc.admin.service.AdminUserManageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 用户管理 Controller（US-014）
 *
 * <p>提供用户封禁/解封、配额调整等管理接口。
 */
@RestController
@RequestMapping("/admin/api/v1/user")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserManageService userManageService;

    /** 分页查询用户列表 */
    @GetMapping("/list")
    public Result<PageResult<Map<String, Object>>> listUsers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(userManageService.listUsers(keyword, status, pageNum, pageSize));
    }

    /** 封禁用户 */
    @PostMapping("/{userId}/ban")
    @AdminLog("封禁用户")
    public Result<Void> banUser(
            @PathVariable Long userId,
            @RequestBody Map<String, String> request) {
        userManageService.banUser(userId, request.get("reason"));
        return Result.success(null);
    }

    /** 解封用户 */
    @PostMapping("/{userId}/unban")
    @AdminLog("解封用户")
    public Result<Void> unbanUser(@PathVariable Long userId) {
        userManageService.unbanUser(userId);
        return Result.success(null);
    }

    /** 调整用户配额 */
    @PostMapping("/{userId}/quota")
    @AdminLog("调整用户配额")
    public Result<Void> adjustQuota(
            @PathVariable Long userId,
            @RequestBody Map<String, Object> request) {
        userManageService.adjustQuota(
                userId,
                ((Number) request.get("tokenQuota")).longValue(),
                ((Number) request.get("callQuota")).longValue(),
                (String) request.get("modelType")
        );
        return Result.success(null);
    }
}
