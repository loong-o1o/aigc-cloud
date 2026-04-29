package com.aigc.admin.controller;

import com.aigc.base.result.Result;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.Map;

/**
 * 账单管理 Controller（US-013）
 */
@RestController
@RequestMapping("/admin/api/v1/billing")
@RequiredArgsConstructor
public class AdminBillingController {

    private final RestTemplate restTemplate;

    @Value("${aigc.services.billing-url:http://aigc-billing}")
    private String billingServiceUrl;

    /**
     * 查询用户账单（管理员视角，可查任意用户）
     */
    @GetMapping("/usage")
    public Result<Object> queryUsage(
            @RequestParam Long userId,
            @RequestParam Long tenantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {

        String url = billingServiceUrl + "/api/v1/billing/usage"
                + "?pageNum=" + pageNum + "&pageSize=" + pageSize;

        Map result = restTemplate.getForObject(url, Map.class);
        return Result.success(result != null ? result.get("data") : null);
    }

    /**
     * 查询用量汇总
     */
    @GetMapping("/summary")
    public Result<Object> querySummary(
            @RequestParam Long userId,
            @RequestParam Long tenantId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        Map result = restTemplate.getForObject(
                billingServiceUrl + "/api/v1/billing/summary", Map.class);
        return Result.success(result != null ? result.get("data") : null);
    }
}
