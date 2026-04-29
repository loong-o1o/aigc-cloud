package com.aigc.billing.controller;

import com.aigc.base.result.PageResult;
import com.aigc.base.result.Result;
import com.aigc.billing.domain.UsageRecord;
import com.aigc.billing.dto.QuotaCheckResult;
import com.aigc.billing.dto.QuotaStatus;
import com.aigc.billing.service.BillingService;
import com.aigc.billing.service.QuotaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 计费服务对外 REST API
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class BillingController {

    private final BillingService billingService;
    private final QuotaService quotaService;

    // ==================== C 端接口 ====================

    /**
     * 查询当前用户配额状态
     */
    @GetMapping("/api/v1/quota/status")
    public Result<QuotaStatus> getQuotaStatus(
            @RequestHeader(value = "X-User-Id") Long userId,
            @RequestHeader(value = "X-Tenant-Id") Long tenantId) {
        return Result.success(billingService.getQuotaStatus(userId, tenantId));
    }

    /**
     * 查询用量明细（分页）
     */
    @GetMapping("/api/v1/billing/usage")
    public Result<PageResult<UsageRecord>> queryUsage(
            @RequestHeader(value = "X-User-Id") Long userId,
            @RequestHeader(value = "X-Tenant-Id") Long tenantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.success(billingService.queryUsageRecords(
                userId, tenantId, startDate, endDate, pageNum, pageSize));
    }

    /**
     * 查询用量汇总（按模型类型）
     */
    @GetMapping("/api/v1/billing/summary")
    public Result<List<Map<String, Object>>> querySummary(
            @RequestHeader(value = "X-User-Id") Long userId,
            @RequestHeader(value = "X-Tenant-Id") Long tenantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return Result.success(billingService.sumUsageByModelType(userId, tenantId, startDate, endDate));
    }

    // ==================== 内部接口（供 aigc-business 调用） ====================

    /**
     * 配额校验（调用前检查）
     */
    @GetMapping("/internal/billing/quota/check")
    public Result<QuotaCheckResult> checkQuota(
            @RequestParam Long userId,
            @RequestParam Long tenantId,
            @RequestParam(required = false) String modelType,
            @RequestParam(defaultValue = "0") int estimatedTokens) {
        return Result.success(billingService.checkQuota(userId, tenantId, modelType, estimatedTokens));
    }

    // ==================== 管理员接口 ====================

    /**
     * 调整用户配额（管理员操作）
     */
    @PostMapping("/admin/api/v1/billing/quota/adjust")
    public Result<Void> adjustQuota(
            @RequestParam Long userId,
            @RequestParam Long tenantId,
            @RequestParam Long parentUserId,
            @RequestParam String modelType,
            @RequestParam Long tokenQuota,
            @RequestParam Long callQuota) {
        quotaService.allocateQuota(parentUserId, userId, tenantId, modelType, tokenQuota, callQuota);
        return Result.success(null);
    }

    /**
     * 重置租户周期配额（定时任务调用）
     */
    @PostMapping("/internal/billing/quota/reset")
    public Result<Void> resetQuota(@RequestParam Long tenantId) {
        quotaService.resetPeriodQuota(tenantId);
        return Result.success(null);
    }
}
