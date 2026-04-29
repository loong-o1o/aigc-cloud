package com.aigc.file.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * 火山云 TOS 配置属性
 */
@Data
@Component
@ConfigurationProperties(prefix = "aigc.tos")
public class TosProperties {

    /** TOS 访问密钥 ID */
    private String accessKeyId;

    /** TOS 访问密钥 Secret */
    private String accessKeySecret;

    /** TOS Endpoint（如 tos-cn-beijing.volces.com） */
    private String endpoint;

    /** TOS 区域（如 cn-beijing） */
    private String region;

    /** 默认 Bucket 名称 */
    private String bucket;

    /** 预签名 URL 默认有效期（默认 1 小时） */
    private Duration presignedUrlExpiry = Duration.ofHours(1);

    /** 文件 Key 前缀（如 aigc/） */
    private String keyPrefix = "aigc/";

    /** 是否启用 CDN 加速（生产环境建议开启） */
    private boolean cdnEnabled = false;

    /** CDN 域名（cdnEnabled=true 时使用） */
    private String cdnDomain;
}
