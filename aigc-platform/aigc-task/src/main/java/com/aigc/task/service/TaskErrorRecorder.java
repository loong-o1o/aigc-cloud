package com.aigc.task.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * 任务错误记录器
 *
 * <p>提供统一的错误记录接口，区分：
 * <ul>
 *   <li>rawError：原始错误（运维排查，仅管理员可见）</li>
 *   <li>friendlyError：中文友好提示（用户可见）</li>
 * </ul>
 */
@Slf4j
@Service
public class TaskErrorRecorder {

    /**
     * 记录任务错误
     *
     * @param taskId        任务 ID
     * @param rawError      原始错误信息
     * @param friendlyError 中文友好提示
     */
    public void recordError(String taskId, String rawError, String friendlyError) {
        log.error("[TaskErrorRecorder] Task error: taskId={}, raw={}, friendly={}",
                taskId, rawError, friendlyError);
        // 实际可写入专用错误日志表或 MongoDB
    }

    /**
     * 从异常中提取错误信息
     */
    public String extractFriendlyMessage(Throwable e) {
        if (e == null) return "未知错误，请稍后重试";
        String message = e.getMessage();
        if (message == null) return "系统内部错误，请稍后重试";

        // 简单关键词匹配
        String lower = message.toLowerCase();
        if (lower.contains("timeout")) return "任务处理超时，请稍后重试";
        if (lower.contains("rate limit")) return "请求过于频繁，请稍后重试";
        if (lower.contains("content")) return "内容不符合规范，请修改后重试";
        return "任务处理失败，请稍后重试";
    }
}
