package com.aigc.admin.controller;

import com.aigc.base.result.Result;
import com.aigc.admin.annotation.AdminLog;
import com.aigc.admin.client.ModelAdminClient;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 模型配置管理 Controller（US-011）
 *
 * <p>提供模型 CRUD、热发布、熔断控制等管理接口。
 * 实际的模型配置存储在 aigc-model 服务，通过 ModelAdminClient 调用。
 */
@RestController
@RequestMapping("/admin/api/v1/model")
@RequiredArgsConstructor
public class AdminModelController {

    private final ModelAdminClient modelAdminClient;

    /**
     * 获取模型列表
     */
    @GetMapping("/list")
    public Result<Object> listModels(@RequestParam(required = false) String modelType) {
        Map result = modelAdminClient.getModelList(modelType != null ? modelType : "TEXT");
        return Result.success(result != null ? result.get("data") : null);
    }

    /**
     * 手动触发熔断（下线模型）
     */
    @PostMapping("/{modelId}/circuit-breaker/trigger")
    @AdminLog("触发模型熔断")
    public Result<Void> triggerCircuitBreaker(@PathVariable String modelId) {
        modelAdminClient.triggerCircuitBreaker(modelId);
        return Result.success(null);
    }

    /**
     * 手动恢复熔断（上线模型）
     */
    @PostMapping("/{modelId}/circuit-breaker/recover")
    @AdminLog("恢复模型熔断")
    public Result<Void> recoverCircuitBreaker(@PathVariable String modelId) {
        modelAdminClient.recoverCircuitBreaker(modelId);
        return Result.success(null);
    }
}
