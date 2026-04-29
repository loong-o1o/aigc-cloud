package com.aigc.model.domain;

import com.aigc.base.entity.BaseTenantEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 模型配置实体
 *
 * <p>存储各 AI 模型的配置信息，包括 API 地址、密钥（加密）、路由权重等。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("model_config")
public class ModelConfig extends BaseTenantEntity {

    /** 平台内部模型 ID（唯一标识，如 doubao-pro-32k） */
    private String modelId;

    /** 模型显示名称 */
    private String modelName;

    /** 厂商标识（volcengine/aliyun/openai/private） */
    private String provider;

    /** 模型类型（TEXT/IMAGE/AUDIO/VIDEO） */
    private String modelType;

    /** 厂商 API 地址（为空时使用适配器默认地址） */
    private String apiEndpoint;

    /** API Key（AES-GCM 加密存储） */
    private String apiKey;

    /** 厂商模型版本号（如 doubao-pro-32k-240615） */
    private String modelVersion;

    /** 路由权重（默认 100，越高被选中概率越大） */
    private Integer weight;

    /** 是否启用（1=启用，0=禁用） */
    private Integer isEnabled;

    /** 备用模型 ID（此模型熔断时自动切换） */
    private String fallbackModelId;

    /** 最大重试次数（默认 3） */
    private Integer maxRetries;

    /** 调用超时时间（秒，默认 30） */
    private Integer timeoutSeconds;
}
