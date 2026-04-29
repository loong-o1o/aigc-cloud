package com.aigc.admin.controller;

import com.aigc.base.result.Result;
import com.aigc.admin.annotation.AdminLog;
import com.aigc.admin.client.TaskAdminClient;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 任务监控 Controller（US-012）
 *
 * <p>管理员可查看任务详情（含原始错误信息），
 * 普通用户只能看到中文友好提示。
 */
@RestController
@RequestMapping("/admin/api/v1/task")
@RequiredArgsConstructor
public class AdminTaskController {

    private final TaskAdminClient taskAdminClient;

    /**
     * 查询任务详情（含原始错误，管理员专用）
     */
    @GetMapping("/{taskId}")
    public Result<Object> getTaskDetail(@PathVariable String taskId) {
        Map detail = taskAdminClient.getTaskDetail(taskId);
        return Result.success(detail != null ? detail.get("data") : null);
    }

    /**
     * 重试失败任务（TODO：需要 aigc-task 提供重试接口）
     */
    @PostMapping("/{taskId}/retry")
    @AdminLog("重试任务")
    public Result<Void> retryTask(@PathVariable String taskId) {
        // 实际实现：重新发布任务消息到 RabbitMQ
        // 此处为占位实现，待 aigc-task 提供重试接口后对接
        return Result.success(null);
    }
}
