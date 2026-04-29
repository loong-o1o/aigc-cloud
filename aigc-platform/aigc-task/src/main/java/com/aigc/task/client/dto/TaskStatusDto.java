package com.aigc.task.client.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 第三方任务状态 DTO（ModelGatewayClient 内部使用）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TaskStatusDto {
    private String status;
    private Integer progress;
    private List<String> resultUrls;
    private String rawError;
    private String friendlyError;
}
