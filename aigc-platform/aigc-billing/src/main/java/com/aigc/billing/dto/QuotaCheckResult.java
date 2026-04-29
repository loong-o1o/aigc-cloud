package com.aigc.billing.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 配额检查结果
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class QuotaCheckResult {

    /** 是否允许调用 */
    private boolean allowed;

    /** Token 剩余量 */
    private long tokenRemaining;

    /** 调用次数剩余量 */
    private long callRemaining;

    public static QuotaCheckResult allowed(long tokenRemaining, long callRemaining) {
        return new QuotaCheckResult(true, tokenRemaining, callRemaining);
    }

    public static QuotaCheckResult denied() {
        return new QuotaCheckResult(false, 0, 0);
    }
}
