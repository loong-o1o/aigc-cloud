package com.aigc.scheduler.job;

import com.aigc.base.result.Result;
import com.aigc.scheduler.client.ModelClient;
import com.aigc.scheduler.constant.JobConstants;
import com.aigc.scheduler.dto.HealthCheckResult;
import com.aigc.scheduler.dto.JobExecutionContext;
import com.aigc.scheduler.service.DistributedLockService;
import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 模型健康检查定时任务
 * <p>
 * 负责执行模型健康检查相关的定时任务：
 * <ul>
 *     <li>全量健康检查：定期检查所有启用模型的可用性</li>
 *     <li>熔断探测：对处于熔断状态的模型进行恢复探测</li>
 * </ul>
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ModelHealthCheckJob {

    private final ModelClient modelClient;
    private final DistributedLockService lockService;

    /**
     * 全量模型健康检查
     * <p>
     * 遍历所有启用的模型，发送探测请求检查其可用性和响应时间。
     * 根据检查结果更新模型的健康状态。
     *
     * @param param 任务参数（未使用）
     */
    @XxlJob(JobConstants.JOB_MODEL_HEALTH_CHECK)
    public void checkAllModels(String param) {
        JobExecutionContext context = JobExecutionContext.create(JobConstants.JOB_MODEL_HEALTH_CHECK, param);
        XxlJobHelper.log("开始执行全量模型健康检查");

        // 获取分布式锁
        boolean executed = lockService.executeWithLock(JobConstants.LOCK_HEALTH_CHECK, () -> {
            try {
                XxlJobHelper.log("获取锁成功，开始健康检查");

                // 1. 获取所有启用的模型
                Result<List<String>> listResult = modelClient.listEnabledModels();
                if (!listResult.isSuccess() || listResult.getData() == null) {
                    String errorMsg = "获取模型列表失败: " + listResult.getMessage();
                    context.markFailure(errorMsg);
                    XxlJobHelper.log(errorMsg);
                    XxlJobHelper.handleFail(errorMsg);
                    return;
                }

                List<String> modelIds = listResult.getData();
                context.addAttribute("totalModels", modelIds.size());
                XxlJobHelper.log("待检查模型数量: {}", modelIds.size());

                if (modelIds.isEmpty()) {
                    context.markSuccess("无模型需要检查");
                    XxlJobHelper.log("无模型需要检查");
                    return;
                }

                // 2. 逐个检查模型健康状态
                int healthyCount = 0;
                int unhealthyCount = 0;
                List<String> unhealthyModels = new ArrayList<>();

                for (String modelId : modelIds) {
                    try {
                        Result<HealthCheckResult> checkResult = modelClient.checkModelHealth(modelId);

                        if (checkResult.isSuccess() && checkResult.getData() != null) {
                            HealthCheckResult health = checkResult.getData();

                            // 更新健康状态
                            modelClient.updateHealthStatus(modelId, health.isHealthy(), health.getLatencyMs());

                            if (health.isHealthy()) {
                                healthyCount++;
                                XxlJobHelper.log("模型 {} 健康，延迟: {}ms", modelId, health.getLatencyMs());
                            } else {
                                unhealthyCount++;
                                unhealthyModels.add(modelId);
                                XxlJobHelper.log("模型 {} 不健康: {}", modelId, health.getErrorMessage());
                            }
                        } else {
                            unhealthyCount++;
                            unhealthyModels.add(modelId);
                            XxlJobHelper.log("模型 {} 检查失败: {}", modelId, checkResult.getMessage());
                        }
                    } catch (Exception e) {
                        unhealthyCount++;
                        unhealthyModels.add(modelId);
                        XxlJobHelper.log("模型 {} 检查异常: {}", modelId, e.getMessage());
                        log.warn("模型健康检查异常: modelId={}", modelId, e);
                    }
                }

                context.addAttribute("healthyCount", healthyCount);
                context.addAttribute("unhealthyCount", unhealthyCount);
                context.addAttribute("unhealthyModels", unhealthyModels);

                String message = String.format("模型健康检查完成: 总数=%d, 健康=%d, 不健康=%d",
                        modelIds.size(), healthyCount, unhealthyCount);
                context.markSuccess(message);
                XxlJobHelper.log(message);

                if (!unhealthyModels.isEmpty()) {
                    XxlJobHelper.log("不健康模型列表: {}", unhealthyModels);
                }
            } catch (Exception e) {
                String errorMsg = "模型健康检查异常: " + e.getMessage();
                context.markFailure(errorMsg);
                log.error("模型健康检查执行异常", e);
                XxlJobHelper.log(errorMsg);
                XxlJobHelper.handleFail(errorMsg);
            }
        });

        if (!executed) {
            String skipMsg = "模型健康检查跳过执行（锁被其他实例持有）";
            context.markSuccess(skipMsg);
            XxlJobHelper.log(skipMsg);
        }

        log.info("模型健康检查执行完成: {}", context);
    }

    /**
     * 熔断恢复探测
     * <p>
     * 对处于熔断状态的模型发送探测请求，检查是否可以恢复服务。
     * 如果探测成功，将模型从熔断状态恢复为正常状态。
     *
     * @param param 任务参数（未使用）
     */
    @XxlJob(JobConstants.JOB_CIRCUIT_BREAKER_PROBE)
    public void probeCircuitBreaker(String param) {
        JobExecutionContext context = JobExecutionContext.create(JobConstants.JOB_CIRCUIT_BREAKER_PROBE, param);
        XxlJobHelper.log("开始执行熔断恢复探测");

        // 获取分布式锁
        boolean executed = lockService.executeWithLock(JobConstants.LOCK_CIRCUIT_BREAKER_PROBE, () -> {
            try {
                XxlJobHelper.log("获取锁成功，开始熔断探测");

                // 1. 获取熔断中的模型列表
                Result<List<String>> listResult = modelClient.listCircuitBreakerOpenModels();
                if (!listResult.isSuccess() || listResult.getData() == null) {
                    String errorMsg = "获取熔断模型列表失败: " + listResult.getMessage();
                    context.markFailure(errorMsg);
                    XxlJobHelper.log(errorMsg);
                    XxlJobHelper.handleFail(errorMsg);
                    return;
                }

                List<String> circuitBreakerModels = listResult.getData();
                context.addAttribute("totalCircuitBreakerModels", circuitBreakerModels.size());
                XxlJobHelper.log("熔断中的模型数量: {}", circuitBreakerModels.size());

                if (circuitBreakerModels.isEmpty()) {
                    context.markSuccess("无熔断模型需要探测");
                    XxlJobHelper.log("无熔断模型需要探测");
                    return;
                }

                // 2. 逐个探测
                int recoveredCount = 0;
                int stillOpenCount = 0;
                List<String> recoveredModels = new ArrayList<>();

                for (String modelId : circuitBreakerModels) {
                    try {
                        Result<HealthCheckResult> probeResult = modelClient.probeCircuitBreaker(modelId);

                        if (probeResult.isSuccess() && probeResult.getData() != null) {
                            HealthCheckResult health = probeResult.getData();

                            if (health.isHealthy()) {
                                recoveredCount++;
                                recoveredModels.add(modelId);
                                XxlJobHelper.log("模型 {} 熔断恢复成功，延迟: {}ms", modelId, health.getLatencyMs());
                            } else {
                                stillOpenCount++;
                                XxlJobHelper.log("模型 {} 仍处于熔断状态: {}", modelId, health.getErrorMessage());
                            }
                        } else {
                            stillOpenCount++;
                            XxlJobHelper.log("模型 {} 探测失败: {}", modelId, probeResult.getMessage());
                        }
                    } catch (Exception e) {
                        stillOpenCount++;
                        XxlJobHelper.log("模型 {} 探测异常: {}", modelId, e.getMessage());
                        log.warn("熔断探测异常: modelId={}", modelId, e);
                    }
                }

                context.addAttribute("recoveredCount", recoveredCount);
                context.addAttribute("stillOpenCount", stillOpenCount);
                context.addAttribute("recoveredModels", recoveredModels);

                String message = String.format("熔断探测完成: 总数=%d, 恢复=%d, 仍熔断=%d",
                        circuitBreakerModels.size(), recoveredCount, stillOpenCount);
                context.markSuccess(message);
                XxlJobHelper.log(message);

                if (!recoveredModels.isEmpty()) {
                    XxlJobHelper.log("恢复的模型列表: {}", recoveredModels);
                }
            } catch (Exception e) {
                String errorMsg = "熔断探测异常: " + e.getMessage();
                context.markFailure(errorMsg);
                log.error("熔断探测执行异常", e);
                XxlJobHelper.log(errorMsg);
                XxlJobHelper.handleFail(errorMsg);
            }
        });

        if (!executed) {
            String skipMsg = "熔断探测跳过执行（锁被其他实例持有）";
            context.markSuccess(skipMsg);
            XxlJobHelper.log(skipMsg);
        }

        log.info("熔断探测执行完成: {}", context);
    }
}
