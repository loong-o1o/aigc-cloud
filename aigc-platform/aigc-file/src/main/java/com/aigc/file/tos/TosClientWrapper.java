package com.aigc.file.tos;

import com.aigc.base.exception.FileException;
import com.aigc.base.enums.ErrorCode;
import com.aigc.file.config.TosProperties;
import com.volcengine.tos.TOSV2;
import com.volcengine.tos.TOSV2ClientBuilder;
import com.volcengine.tos.TosClientException;
import com.volcengine.tos.TosServerException;
import com.volcengine.tos.auth.StaticCredentials;
import com.volcengine.tos.model.object.*;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.time.Duration;

/**
 * 火山云 TOS SDK 封装
 *
 * <p>封装 TOS SDK 的底层操作，提供：
 * <ul>
 *   <li>对象上传（PutObject）</li>
 *   <li>预签名 URL 生成（GetPresignedUrl）</li>
 *   <li>对象删除（DeleteObject）</li>
 * </ul>
 *
 * <p>所有 TOS 异常统一转换为 {@link FileException}，
 * 上层服务无需感知 TOS SDK 细节。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class TosClientWrapper {

    private final TosProperties tosProperties;

    private TOSV2 tosClient;

    @PostConstruct
    public void init() {
        tosClient = new TOSV2ClientBuilder()
                .build(tosProperties.getRegion(),
                        tosProperties.getEndpoint(),
                        new StaticCredentials(
                                tosProperties.getAccessKeyId(),
                                tosProperties.getAccessKeySecret()
                        ));
        log.info("[TosClientWrapper] TOS client initialized: endpoint={}, bucket={}",
                tosProperties.getEndpoint(), tosProperties.getBucket());
    }

    /**
     * 上传对象到 TOS
     *
     * @param bucket      Bucket 名称
     * @param key         对象 Key（路径）
     * @param inputStream 文件输入流
     * @param contentLength 文件大小（字节）
     * @param contentType MIME 类型
     */
    public void putObject(String bucket, String key, InputStream inputStream,
                          long contentLength, String contentType) {
        try {
            // TODO: 上传tos未提供 MIME
            PutObjectInput input = new PutObjectInput()
                    .setBucket(bucket)
                    .setKey(key)
                    .setContent(inputStream)
                    .setContentLength(contentLength);

            tosClient.putObject(input);
            log.debug("[TosClientWrapper] Object uploaded: bucket={}, key={}, size={}",
                    bucket, key, contentLength);
        } catch (TosClientException | TosServerException e) {
            log.error("[TosClientWrapper] Failed to upload object: bucket={}, key={}", bucket, key, e);
            throw new FileException(ErrorCode.FILE_UPLOAD_FAILED,
                    "文件上传失败，请稍后重试", e);
        }
    }

    /**
     * 生成预签名 URL（私有文件临时访问）
     *
     * @param bucket Bucket 名称
     * @param key    对象 Key
     * @param expiry 有效期
     * @return 预签名 URL
     */
    public String generatePresignedUrl(String bucket, String key, Duration expiry) {
        try {
            PreSignedURLInput input = new PreSignedURLInput()
                    .setBucket(bucket)
                    .setKey(key)
                    .setHttpMethod(com.volcengine.tos.comm.HttpMethod.GET)
                    .setExpires((int) expiry.getSeconds());

            PreSignedURLOutput output = tosClient.preSignedURL(input);
            return output.getSignedUrl();
        } catch (TosClientException | TosServerException e) {
            log.error("[TosClientWrapper] Failed to generate presigned URL: bucket={}, key={}", bucket, key, e);
            throw new FileException(ErrorCode.FILE_NOT_FOUND,
                    "文件访问链接生成失败", e);
        }
    }

    /**
     * 删除 TOS 对象
     *
     * @param bucket Bucket 名称
     * @param key    对象 Key
     */
    public void deleteObject(String bucket, String key) {
        try {
            DeleteObjectInput input = new DeleteObjectInput()
                    .setBucket(bucket)
                    .setKey(key);
            tosClient.deleteObject(input);
            log.debug("[TosClientWrapper] Object deleted: bucket={}, key={}", bucket, key);
        } catch (TosClientException | TosServerException e) {
            log.error("[TosClientWrapper] Failed to delete object: bucket={}, key={}", bucket, key, e);
            throw new FileException(ErrorCode.FILE_NOT_FOUND,
                    "文件删除失败", e);
        }
    }

    /**
     * 检查对象是否存在
     */
    public boolean objectExists(String bucket, String key) {
        try {
            HeadObjectV2Input input = new HeadObjectV2Input()
                    .setBucket(bucket)
                    .setKey(key);
            tosClient.headObject(input);
            return true;
        } catch (TosServerException e) {
            if (e.getStatusCode() == 404) return false;
            throw new FileException(ErrorCode.FILE_NOT_FOUND, "文件查询失败", e);
        } catch (TosClientException e) {
            throw new FileException(ErrorCode.FILE_NOT_FOUND, "文件查询失败", e);
        }
    }
}
