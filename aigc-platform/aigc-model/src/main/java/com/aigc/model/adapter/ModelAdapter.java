package com.aigc.model.adapter;

import com.aigc.base.enums.ModelType;
import com.aigc.model.domain.ModelConfig;
import com.aigc.model.dto.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Set;

/**
 * 模型适配器接口
 *
 * <p>每个 AI 厂商实现此接口，负责：
 * <ul>
 *   <li>将统一请求参数转换为厂商特定参数</li>
 *   <li>调用厂商 API（通过 WebClient）</li>
 *   <li>将厂商响应转换为统一响应</li>
 * </ul>
 *
 * <p>新增厂商只需实现此接口并注册到 {@link ModelAdapterFactory}，
 * 无需修改核心调用逻辑。
 */
public interface ModelAdapter {

    /**
     * 获取厂商标识（如 volcengine、aliyun、openai、private）
     */
    String getProvider();

    /**
     * 获取支持的模型类型
     */
    Set<ModelType> supportedTypes();

    // ==================== 请求转换 ====================

    /**
     * 将统一文本请求转换为厂商特定请求体
     */
    Object convertRequest(UnifiedTextRequest request, ModelConfig config);

    /**
     * 将统一图像请求转换为厂商特定请求体
     */
    Object convertImageRequest(UnifiedImageRequest request, ModelConfig config);

    /**
     * 将统一视频请求转换为厂商特定请求体
     */
    Object convertVideoRequest(UnifiedVideoRequest request, ModelConfig config);

    /**
     * 将统一音频请求转换为厂商特定请求体
     */
    Object convertAudioRequest(UnifiedAudioRequest request, ModelConfig config);

    // ==================== API 调用 ====================

    /**
     * 调用文本生成 API（流式）
     *
     * @param vendorRequest 厂商特定请求体
     * @param config        模型配置（含 API Key、Endpoint）
     * @return 逐 Token 字符串流（SSE 解析后的纯文本）
     */
    Flux<String> callTextStream(Object vendorRequest, ModelConfig config);

    /**
     * 调用文本生成 API（非流式）
     */
    Mono<Object> callText(Object vendorRequest, ModelConfig config);

    /**
     * 提交图像生成任务（异步）
     *
     * @return 第三方任务 ID
     */
    Mono<String> submitImageTask(Object vendorRequest, ModelConfig config);

    /**
     * 提交视频生成任务（异步）
     *
     * @return 第三方任务 ID
     */
    Mono<String> submitVideoTask(Object vendorRequest, ModelConfig config);

    /**
     * 调用 TTS 音频生成 API（同步）
     *
     * @return 音频字节数组
     */
    Mono<byte[]> callAudio(Object vendorRequest, ModelConfig config);

    /**
     * 查询第三方异步任务状态
     */
    Mono<ThirdPartyTaskStatus> queryTaskStatus(String thirdPartyTaskId);

    // ==================== 响应转换 ====================

    /**
     * 将厂商文本响应转换为统一响应
     */
    UnifiedResponse convertTextResponse(Object vendorResponse);
}
