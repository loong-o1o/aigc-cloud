package com.aigc.file.controller;

import com.aigc.base.result.Result;
import com.aigc.file.domain.FileMetadata;
import com.aigc.file.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * 文件存储服务对外 REST API
 *
 * <p>提供文件上传、预签名 URL 生成、删除、查询接口。
 * 供 aigc-business、aigc-task 等内部服务调用。
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/file")
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    /**
     * 上传文件（multipart/form-data）
     *
     * <p>供前端直接上传用户文件（如参考图像）。
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<FileMetadata> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "taskId", required = false) String taskId,
            @RequestParam(value = "accessLevel", defaultValue = "PRIVATE") String accessLevel,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-Tenant-Id", required = false) Long tenantId) throws IOException {

        FileMetadata metadata = fileStorageService.upload(
                file.getInputStream(),
                file.getOriginalFilename(),
                file.getContentType(),
                file.getSize(),
                taskId,
                userId,
                tenantId,
                accessLevel
        );
        return Result.success(metadata);
    }

    /**
     * 内部接口：上传字节数组（供 aigc-task Worker 调用）
     */
    @PostMapping("/internal/upload-bytes")
    public Result<FileMetadata> uploadBytes(
            @RequestBody Map<String, Object> request,
            @RequestHeader(value = "X-User-Id", required = false) Long userId,
            @RequestHeader(value = "X-Tenant-Id", required = false) Long tenantId) {

        byte[] bytes = java.util.Base64.getDecoder().decode((String) request.get("data"));
        String fileName = (String) request.get("fileName");
        String contentType = (String) request.get("contentType");
        String taskId = (String) request.get("taskId");

        FileMetadata metadata = fileStorageService.uploadBytes(
                bytes, fileName, contentType, taskId, userId, tenantId);
        return Result.success(metadata);
    }

    /**
     * 生成预签名 URL
     *
     * @param fileKey 文件 Key
     * @param expiry  有效期（秒，默认 3600）
     */
    @GetMapping("/presigned-url")
    public Result<String> getPresignedUrl(
            @RequestParam String fileKey,
            @RequestParam(defaultValue = "3600") long expiry) {
        String url = fileStorageService.generatePresignedUrl(fileKey, Duration.ofSeconds(expiry));
        return Result.success(url);
    }

    /**
     * 根据 taskId 查询关联文件列表
     */
    @GetMapping("/list")
    public Result<List<FileMetadata>> listByTaskId(@RequestParam String taskId) {
        return Result.success(fileStorageService.listByTaskId(taskId));
    }

    /**
     * 删除文件
     */
    @DeleteMapping
    public Result<Void> delete(@RequestParam String fileKey,
                                @RequestHeader(value = "X-User-Id", required = false) Long userId) {
        fileStorageService.delete(fileKey);
        return Result.success(null);
    }
}
