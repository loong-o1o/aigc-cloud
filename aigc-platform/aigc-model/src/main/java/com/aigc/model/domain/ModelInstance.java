package com.aigc.model.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 模型实例（路由选择的基本单元）
 *
 * <p>一个 modelId 可以对应多个实例（如同一模型的多个 API Key 或多个区域），
 * 路由服务从中选择最优实例。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModelInstance {

    /** 实例唯一标识（通常等于 modelId，多实例时加后缀） */
    private String instanceId;

    /** 平台内部模型 ID */
    private String modelId;

    /** 厂商标识 */
    private String provider;

    /** 路由权重（越高被选中概率越大） */
    private int weight;

    /** 备用模型 ID（此实例熔断时切换） */
    private String fallbackModelId;

    /** 健康状态：HEALTHY / DEGRADED / CIRCUIT_OPEN */
    private String healthStatus;
}
