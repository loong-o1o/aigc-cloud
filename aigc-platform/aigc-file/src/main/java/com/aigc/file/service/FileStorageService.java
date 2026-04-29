package com.aigc.file.service;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.exception.FileException;
import com.aigc.file.config.TosProperties;
import com.aigc.file.domain.FileMetadata;
import com.aigc.file.mapper.FileMetadataMapper;
import com.aigc.file.tos.TosClientWrapper;
import com.aigc.tools.file.FileTypeUtils;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 文件存储服务
 *
 * <p>提供统一的文件操作接口，封装 TOS 细节：
 * <ul>
 *   <li>上传：生成规范化 Key → 上传 TOS → 保存元数据</li>
 *   <li>预签名 URL：支持自定义有效期</li>
 *   <li>删除：同步清理 TOS 对象 + 元数据</li>
 *   <li>查询：按 taskId 查询关联文件列表</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FileStorageService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    private final TosClientWrapper tosClient;
    private final TosProperties tosProperties;
    private final FileMetadataMapper fileMetadataMapper;

    /**
     * 上传文件到 TOS
     *
     * @param inputStream   文件输入流
     * @param originalName  原始文件名
     * @param contentType   MIME 类型
     * @param contentLength 文件大小（字节）
     * @param taskId        关联任务 ID（可为 null）
     * @param userId        上传用户 ID
     * @param tenantId      租户 ID
     * @param accessLevel   访问权限（PUBLIC / PRIVATE）
     * @return 文件元数据
     */
    @Transactional
    public FileMetadata upload(InputStream inputStream, String originalName,
                               String contentType, long contentLength,
                               String taskId, Long userId, Long tenantId,
                               String accessLevel) {
        // 1. 生成规范化 TOS Key
        String extension = extractExtension(originalName, contentType);
        String fileKey = buildFileKey(taskId, extension);
        String bucket = tosProperties.getBucket();

        // 2. 上传到 TOS
        tosClient.putObject(bucket, fileKey, inputStream, contentLength, contentType);

        // 3. 保存元数据到 MySQL
        FileMetadata metadata = new FileMetadata();
        metadata.setFileKey(fileKey);
        metadata.setOriginalName(originalName);
        metadata.setFileSize(contentLength);
        metadata.setContentType(contentType);
        metadata.setExtension(extension);
        metadata.setBucket(bucket);
        metadata.setTaskId(taskId);
        metadata.setUserId(userId);
        metadata.setTenantId(tenantId);
        metadata.setAccessLevel(accessLevel != null ? accessLevel : "PRIVATE");

        // 公开文件生成永久访问 URL
        if ("PUBLIC".equals(accessLevel)) {
            String publicUrl = buildPublicUrl(bucket, fileKey);
            metadata.setAccessUrl(publicUrl);
        }

        fileMetadataMapper.insert(metadata);
        log.info("[FileStorageService] File uploaded: key={}, size={}, taskId={}", fileKey, contentLength, taskId);
        return metadata;
    }

    /**
     * 上传字节数组（音频/图像生成结果）
     */
    @Transactional
    public FileMetadata uploadBytes(byte[] bytes, String fileName, String contentType,
                                    String taskId, Long userId, Long tenantId) {
        java.io.ByteArrayInputStream inputStream = new java.io.ByteArrayInputStream(bytes);
        return upload(inputStream, fileName, contentType, bytes.length, taskId, userId, tenantId, "PRIVATE");
    }

    /**
     * 生成预签名 URL（私有文件临时访问）
     *
     * @param fileKey 文件 Key
     * @param expiry  有效期（null 时使用默认配置）
     * @return 预签名 URL
     */
    public String generatePresignedUrl(String fileKey, Duration expiry) {
        Duration effectiveExpiry = expiry != null ? expiry : tosProperties.getPresignedUrlExpiry();
        String bucket = tosProperties.getBucket();

        // 若启用 CDN，通过 CDN 域名生成 URL
        if (tosProperties.isCdnEnabled() && tosProperties.getCdnDomain() != null) {
            return buildCdnPresignedUrl(fileKey, effectiveExpiry);
        }

        return tosClient.generatePresignedUrl(bucket, fileKey, effectiveExpiry);
    }

    /**
     * 根据文件元数据 ID 生成预签名 URL
     */
    public String generatePresignedUrlById(Long fileId, Duration expiry) {
        FileMetadata metadata = fileMetadataMapper.selectById(fileId);
        if (metadata == null) {
            throw new FileException(ErrorCode.FILE_NOT_FOUND, "文件不存在", null);
        }

        // 公开文件直接返回永久 URL
        if ("PUBLIC".equals(metadata.getAccessLevel()) && metadata.getAccessUrl() != null) {
            return metadata.getAccessUrl();
        }

        return generatePresignedUrl(metadata.getFileKey(), expiry);
    }

    /**
     * 删除文件（同步清理 TOS 对象 + 元数据）
     *
     * @param fileKey 文件 Key
     */
    @Transactional
    public void delete(String fileKey) {
        // 1. 删除 TOS 对象
        tosClient.deleteObject(tosProperties.getBucket(), fileKey);

        // 2. 逻辑删除元数据
        fileMetadataMapper.update(null,
                new LambdaUpdateWrapper<FileMetadata>()
                        .eq(FileMetadata::getFileKey, fileKey)
                        .set(FileMetadata::getDeleted, 1));

        log.info("[FileStorageService] File deleted: key={}", fileKey);
    }

    /**
     * 根据 taskId 查询关联文件列表
     */
    public List<FileMetadata> listByTaskId(String taskId) {
        return fileMetadataMapper.selectList(
                new LambdaQueryWrapper<FileMetadata>()
                        .eq(FileMetadata::getTaskId, taskId)
                        .eq(FileMetadata::getDeleted, 0)
                        .orderByAsc(FileMetadata::getCreateTime)
        );
    }

    /**
     * 根据 fileKey 查询元数据
     */
    public FileMetadata getByFileKey(String fileKey) {
        FileMetadata metadata = fileMetadataMapper.selectOne(
                new LambdaQueryWrapper<FileMetadata>()
                        .eq(FileMetadata::getFileKey, fileKey)
                        .eq(FileMetadata::getDeleted, 0)
        );
        if (metadata == null) {
            throw new FileException(ErrorCode.FILE_NOT_FOUND, "文件不存在", null);
        }
        return metadata;
    }

    // ==================== 私有方法 ====================

    /**
     * 构建规范化 TOS Key
     *
     * <p>格式：{prefix}{type}/{date}/{taskId}/{uuid}.{ext}
     * <p>示例：aigc/image/2026/04/27/123456789/abc123.jpg
     */
    private String buildFileKey(String taskId, String extension) {
        String date = LocalDate.now().format(DATE_FORMATTER);
        String uuid = java.util.UUID.randomUUID().toString().replace("-", "");
        String prefix = tosProperties.getKeyPrefix();

        if (taskId != null && !taskId.isBlank()) {
            return String.format("%s%s/%s/%s.%s", prefix, date, taskId, uuid, extension);
        }
        return String.format("%s%s/%s.%s", prefix, date, uuid, extension);
    }

    /**
     * 从文件名或 MIME 类型提取扩展名
     */
    private String extractExtension(String originalName, String contentType) {
        if (originalName != null && originalName.contains(".")) {
            return originalName.substring(originalName.lastIndexOf('.') + 1).toLowerCase();
        }
        // 从 MIME 类型推断
        if (contentType != null) {
            return switch (contentType) {
                case "image/jpeg" -> "jpg";
                case "image/png" -> "png";
                case "image/webp" -> "webp";
                case "video/mp4" -> "mp4";
                case "audio/mpeg" -> "mp3";
                case "audio/wav" -> "wav";
                default -> "bin";
            };
        }
        return "bin";
    }

    /**
     * 构建公开文件的永久访问 URL
     */
    private String buildPublicUrl(String bucket, String fileKey) {
        if (tosProperties.isCdnEnabled() && tosProperties.getCdnDomain() != null) {
            return "https://" + tosProperties.getCdnDomain() + "/" + fileKey;
        }
        return "https://" + bucket + "." + tosProperties.getEndpoint() + "/" + fileKey;
    }

    /**
     * 通过 CDN 生成预签名 URL（简化实现）
     */
    private String buildCdnPresignedUrl(String fileKey, Duration expiry) {
        // 实际 CDN 预签名需要根据 CDN 厂商 SDK 实现
        // 此处降级为 TOS 直接预签名
        return tosClient.generatePresignedUrl(tosProperties.getBucket(), fileKey, expiry);
    }
}
