package com.aigc.model.domain;

import com.aigc.base.entity.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 参数映射规则实体
 *
 * <p>存储统一参数名到厂商特定参数路径的映射规则，
 * 支持运行时动态调整，无需重新部署。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("param_mapping")
public class ParamMapping extends BaseEntity {

    /** 关联的模型 ID */
    private String modelId;

    /** 统一参数名（如 maxTokens） */
    private String unifiedParam;

    /** 厂商参数路径（如 parameters.max_tokens，支持点号分隔的嵌套路径） */
    private String vendorParam;

    /**
     * 转换规则（JSON 格式，可选）
     *
     * <p>示例：{"type": "rename"} 表示仅重命名
     * {"type": "value_map", "map": {"true": 1, "false": 0}} 表示值映射
     */
    private String transformRule;
}
