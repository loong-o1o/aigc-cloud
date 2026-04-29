package com.aigc.model.mapper;

import com.aigc.model.domain.ModelConfig;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 模型配置 Mapper
 */
@Mapper
public interface ModelConfigMapper extends BaseMapper<ModelConfig> {
}
