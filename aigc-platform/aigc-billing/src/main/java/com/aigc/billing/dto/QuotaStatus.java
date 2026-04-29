package com.aigc.billing.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 配额状态响应
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class QuotaStatus {

    private Long userId;
    private Long tenantId;

    /** Token 配额上限（-1 表示不限制） */
    private Long tokenQuota;

    /** 已用 Token 数 */
    private Long tokenUsed;

    /** Token 剩余量 */
    public Long getTokenRemaining() {
        if (tokenQuota == null || tokenQuota == -1) return Long.MAX_VALUE;
        return Math.max(0, tokenQuota - (tokenUsed != null ? tokenUsed : 0));
    }

    /** 调用次数配额上限 */
    private Long callQuota;

    /** 已用调用次数 */
    private Long callUsed;

    /** 调用次数剩余量 */
    public Long getCallRemaining() {
        if (callQuota == null || callQuota == -1) return Long.MAX_VALUE;
        return Math.max(0, callQuota - (callUsed != null ? callUsed : 0));
    }

    /** 是否无限制 */
    private boolean unlimited;

    /** 预警阈值（百分比） */
    private Integer warningThreshold;

    /** Token 使用率（百分比） */
    public double getTokenUsageRate() {
        if (tokenQuota == null || tokenQuota <= 0) return 0;
        return (double) (tokenUsed != null ? tokenUsed : 0) / tokenQuota * 100;
    }
}
