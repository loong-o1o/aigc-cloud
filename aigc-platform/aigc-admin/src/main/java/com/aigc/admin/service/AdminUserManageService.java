package com.aigc.admin.service;

import com.aigc.base.result.PageResult;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 管理员用户管理服务
 *
 * <p>通过 RestTemplate 调用 aigc-business 服务操作用户数据，
 * 也可直接操作共享数据库（根据部署架构决定）。
 *
 * <p>此处采用直接操作数据库的方式（admin 服务有读写 aigc_business 库的权限）。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserManageService {

    private final RestTemplate restTemplate;

    @Value("${aigc.services.business-url:http://aigc-business}")
    private String businessServiceUrl;

    @Value("${aigc.services.billing-url:http://aigc-billing}")
    private String billingServiceUrl;

    /**
     * 分页查询用户列表（调用 aigc-business 内部接口）
     */
    public PageResult<Map<String, Object>> listUsers(String keyword, String status,
                                                      int pageNum, int pageSize) {
        // 简化实现：返回空列表，实际应调用 aigc-business 内部查询接口
        return PageResult.of(pageNum, pageSize, 0, List.of());
    }

    /**
     * 封禁用户
     */
    public void banUser(Long userId, String reason) {
        try {
            restTemplate.postForEntity(
                    businessServiceUrl + "/internal/user/" + userId + "/ban?reason=" + reason,
                    null, Map.class);
            log.info("[AdminUserManageService] User banned: userId={}, reason={}", userId, reason);
        } catch (Exception e) {
            log.error("[AdminUserManageService] Failed to ban user: userId={}", userId, e);
            throw new RuntimeException("封禁用户失败：" + e.getMessage());
        }
    }

    /**
     * 解封用户
     */
    public void unbanUser(Long userId) {
        try {
            restTemplate.postForEntity(
                    businessServiceUrl + "/internal/user/" + userId + "/unban",
                    null, Map.class);
            log.info("[AdminUserManageService] User unbanned: userId={}", userId);
        } catch (Exception e) {
            log.error("[AdminUserManageService] Failed to unban user: userId={}", userId, e);
            throw new RuntimeException("解封用户失败：" + e.getMessage());
        }
    }

    /**
     * 调整用户配额（调用 aigc-billing 接口）
     */
    public void adjustQuota(Long userId, Long tokenQuota, Long callQuota, String modelType) {
        try {
            restTemplate.postForEntity(
                    billingServiceUrl + "/admin/api/v1/billing/quota/adjust"
                            + "?userId=" + userId
                            + "&tenantId=0"
                            + "&parentUserId=0"
                            + "&modelType=" + (modelType != null ? modelType : "ALL")
                            + "&tokenQuota=" + tokenQuota
                            + "&callQuota=" + callQuota,
                    null, Map.class);
            log.info("[AdminUserManageService] Quota adjusted: userId={}, tokenQuota={}", userId, tokenQuota);
        } catch (Exception e) {
            log.error("[AdminUserManageService] Failed to adjust quota: userId={}", userId, e);
            throw new RuntimeException("调整配额失败：" + e.getMessage());
        }
    }
}
