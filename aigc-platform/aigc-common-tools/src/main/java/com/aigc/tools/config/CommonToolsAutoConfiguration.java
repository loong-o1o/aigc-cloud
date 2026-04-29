package com.aigc.tools.config;

import com.aigc.tools.id.SnowflakeIdGenerator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 通用工具自动配置
 */
@Configuration
public class CommonToolsAutoConfiguration {

    /**
     * 雪花算法 ID 生成器
     */
    @Bean
    @ConditionalOnMissingBean(SnowflakeIdGenerator.class)
    public SnowflakeIdGenerator snowflakeIdGenerator() {
        return new SnowflakeIdGenerator();
    }
}
