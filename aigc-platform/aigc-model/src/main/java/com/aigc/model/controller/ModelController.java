package com.aigc.model.controller;

import com.aigc.base.result.Result;
import com.aigc.model.domain.ModelConfig;
import com.aigc.model.dto.*;
import com.aigc.model.service.ModelConfigService;
import com.aigc.model.service.ModelGatewayService;
import com.aigc.model.service.ModelRouterService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

/**
 * 模型服务对外 REST API
 *
 * <p>供 aigc-business、aigc-task 等内部服务调用（内部接口，不对外暴露）。
 * 路径前缀 /internal/model 在网关层不做 JWT 认证（内部服务间调用）。
 */
@Slf4j
@RestController
@RequestMapping("/internal/model")
@RequiredArgsConstructor
public class ModelController {

    private final ModelGatewayService modelGatewayService;
    private final ModelConfigService modelConfigService;
    private final ModelRouterService routerService;

    /**
     * 文本生成（流式 SSE）
     *
     * <p>返回 text/event-stream，逐 Token 推送。
     */
    @PostMapping(value = "/text/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> generateTextStream(@RequestBody UnifiedTextRequest request) {
        log.debug("[ModelController] Text stream request: modelId={}, userId={}",
                request.getModelId(), request.getUserId());
        return modelGatewayService.generateTextStream(request);
    }

    /**
     * 文本生成（非流式）
     */
    @PostMapping("/text")
    public Mono<Result<UnifiedResponse>> generateText(@RequestBody UnifiedTextRequest request) {
        return modelGatewayService.generateText(request)
                .map(Result::success);
    }

    /**
     * 提交图像生成任务
     *
     * @return 第三方任务 ID
     */
    @PostMapping("/image/submit")
    public Mono<Result<String>> submitImageTask(@RequestBody UnifiedImageRequest request) {
        return modelGatewayService.submitImageTask(request)
                .map(Result::success);
    }

    /**
     * 提交视频生成任务
     *
     * @return 第三方任务 ID
     */
    @PostMapping("/video/submit")
    public Mono<Result<String>> submitVideoTask(@RequestBody UnifiedVideoRequest request) {
        return modelGatewayService.submitVideoTask(request)
                .map(Result::success);
    }

    /**
     * TTS 音频生成
     *
     * @return 音频字节数组（Base64 编码后返回）
     */
    @PostMapping("/audio/tts")
    public Mono<Result<byte[]>> generateAudio(@RequestBody UnifiedAudioRequest request) {
        return modelGatewayService.generateAudio(request)
                .map(Result::success);
    }

    /**
     * 查询第三方异步任务状态
     */
    @GetMapping("/task/status")
    public Mono<Result<ThirdPartyTaskStatus>> queryTaskStatus(
            @RequestParam String provider,
            @RequestParam String thirdPartyTaskId) {
        return modelGatewayService.queryTaskStatus(provider, thirdPartyTaskId)
                .map(Result::success);
    }

    /**
     * 获取可用模型列表
     */
    @GetMapping("/config/list")
    public Result<List<ModelConfig>> listModels(@RequestParam(required = false) String modelType) {
        List<ModelConfig> configs = modelType != null
                ? modelConfigService.listByType(modelType)
                : modelConfigService.listByType("TEXT");
        return Result.success(configs);
    }

    /**
     * 手动触发熔断（admin 调用）
     */
    @PostMapping("/circuit-breaker/trigger")
    public Mono<Result<Void>> triggerCircuitBreaker(@RequestParam String modelId) {
        return routerService.triggerCircuitBreaker(modelId)
                .thenReturn(Result.<Void>success(null));
    }

    /**
     * 手动恢复熔断（admin 调用）
     */
    @PostMapping("/circuit-breaker/recover")
    public Mono<Result<Void>> recoverCircuitBreaker(@RequestParam String modelId) {
        return routerService.recoverCircuitBreaker(modelId)
                .thenReturn(Result.<Void>success(null));
    }
}
