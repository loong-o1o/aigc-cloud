package com.aigc.model.service;

import com.aigc.model.dto.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * 模型网关服务接口 — 统一模型调用入口
 *
 * <p>屏蔽各 AI 厂商的差异，上层服务（aigc-business、aigc-task）
 * 只需调用此接口，无需关心底层厂商实现。
 */
public interface ModelGatewayService {

    /**
     * 文本生成（流式）
     *
     * @param request 统一文本请求
     * @return 逐 Token 的字符串流
     */
    Flux<String> generateTextStream(UnifiedTextRequest request);

    /**
     * 文本生成（非流式）
     *
     * @param request 统一文本请求
     * @return 完整响应
     */
    Mono<UnifiedResponse> generateText(UnifiedTextRequest request);

    /**
     * 图像生成（异步提交）
     *
     * @param request 统一图像请求
     * @return 第三方任务 ID（用于后续查询状态）
     */
    Mono<String> submitImageTask(UnifiedImageRequest request);

    /**
     * 视频生成（异步提交）
     *
     * @param request 统一视频请求
     * @return 第三方任务 ID
     */
    Mono<String> submitVideoTask(UnifiedVideoRequest request);

    /**
     * 音频生成（TTS，同步）
     *
     * @param request 统一音频请求
     * @return 音频字节数组
     */
    Mono<byte[]> generateAudio(UnifiedAudioRequest request);

    /**
     * 查询第三方异步任务状态
     *
     * @param provider         厂商标识（volcengine/aliyun/openai/private）
     * @param thirdPartyTaskId 第三方任务 ID
     * @return 任务状态
     */
    Mono<ThirdPartyTaskStatus> queryTaskStatus(String provider, String thirdPartyTaskId);
}
