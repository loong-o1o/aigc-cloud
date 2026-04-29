package com.aigc.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 第三方任务状态（用于查询异步任务，如图像/视频生成）
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ThirdPartyTaskStatus {

    /** 第三方任务 ID */
    private String thirdPartyTaskId;

    /** 任务状态：PENDING / PROCESSING / SUCCESS / FAILED */
    private String status;

    /** 进度（0-100） */
    private Integer progress;

    /** 生成结果 URL 列表（成功时） */
    private List<String> resultUrls;

    /** 原始错误信息（失败时） */
    private String rawError;

    /** 中文友好错误提示（失败时） */
    private String friendlyError;
}
