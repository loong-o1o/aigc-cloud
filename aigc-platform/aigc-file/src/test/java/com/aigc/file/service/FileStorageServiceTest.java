package com.aigc.file.service;

import com.aigc.file.config.TosProperties;
import com.aigc.file.domain.FileMetadata;
import com.aigc.file.mapper.FileMetadataMapper;
import com.aigc.file.tos.TosClientWrapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * FileStorageService 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("FileStorageService - 文件存储服务测试")
class FileStorageServiceTest {

    @Mock
    private TosClientWrapper tosClient;

    @Mock
    private FileMetadataMapper fileMetadataMapper;

    private TosProperties tosProperties;
    private FileStorageService fileStorageService;

    @BeforeEach
    void setUp() {
        tosProperties = new TosProperties();
        tosProperties.setBucket("test-bucket");
        tosProperties.setEndpoint("tos-cn-beijing.volces.com");
        tosProperties.setKeyPrefix("aigc/");
        tosProperties.setPresignedUrlExpiry(Duration.ofHours(1));

        fileStorageService = new FileStorageService(tosClient, tosProperties, fileMetadataMapper);
    }

    @Test
    @DisplayName("上传文件应调用 TOS 并保存元数据")
    void shouldUploadFileAndSaveMetadata() {
        byte[] content = "test content".getBytes();
        ByteArrayInputStream inputStream = new ByteArrayInputStream(content);

        doNothing().when(tosClient).putObject(anyString(), anyString(), any(), anyLong(), anyString());
        when(fileMetadataMapper.insert(any(FileMetadata.class))).thenReturn(1);

        FileMetadata result = fileStorageService.upload(
                inputStream, "test.jpg", "image/jpeg", content.length,
                "task-001", 1L, 1L, "PRIVATE");

        assertThat(result).isNotNull();
        assertThat(result.getFileKey()).contains("aigc/");
        assertThat(result.getExtension()).isEqualTo("jpg");
        assertThat(result.getBucket()).isEqualTo("test-bucket");
        assertThat(result.getTaskId()).isEqualTo("task-001");

        verify(tosClient).putObject(eq("test-bucket"), anyString(), any(), eq((long) content.length), eq("image/jpeg"));
        verify(fileMetadataMapper).insert(any(FileMetadata.class));
    }

    @Test
    @DisplayName("生成预签名 URL 应调用 TOS 客户端")
    void shouldGeneratePresignedUrl() {
        String fileKey = "aigc/2026/04/27/task-001/abc123.jpg";
        String expectedUrl = "https://test-bucket.tos-cn-beijing.volces.com/" + fileKey + "?X-Tos-Signature=xxx";

        when(tosClient.generatePresignedUrl(anyString(), anyString(), any())).thenReturn(expectedUrl);

        String url = fileStorageService.generatePresignedUrl(fileKey, Duration.ofHours(2));

        assertThat(url).isEqualTo(expectedUrl);
        verify(tosClient).generatePresignedUrl("test-bucket", fileKey, Duration.ofHours(2));
    }

    @Test
    @DisplayName("删除文件应调用 TOS 删除并逻辑删除元数据")
    void shouldDeleteFileAndMetadata() {
        String fileKey = "aigc/2026/04/27/task-001/abc123.jpg";

        doNothing().when(tosClient).deleteObject(anyString(), anyString());
        when(fileMetadataMapper.update(any(), any())).thenReturn(1);

        fileStorageService.delete(fileKey);

        verify(tosClient).deleteObject("test-bucket", fileKey);
        verify(fileMetadataMapper).update(any(), any());
    }

    @Test
    @DisplayName("公开文件上传应生成永久访问 URL")
    void shouldGeneratePermanentUrlForPublicFile() {
        byte[] content = "image data".getBytes();
        ByteArrayInputStream inputStream = new ByteArrayInputStream(content);

        doNothing().when(tosClient).putObject(anyString(), anyString(), any(), anyLong(), anyString());
        when(fileMetadataMapper.insert(any(FileMetadata.class))).thenReturn(1);

        FileMetadata result = fileStorageService.upload(
                inputStream, "public.jpg", "image/jpeg", content.length,
                null, 1L, 1L, "PUBLIC");

        assertThat(result.getAccessUrl()).isNotNull().contains("test-bucket");
        assertThat(result.getAccessLevel()).isEqualTo("PUBLIC");
    }
}
