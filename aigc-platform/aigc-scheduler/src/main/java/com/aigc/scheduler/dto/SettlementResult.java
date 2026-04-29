package com.aigc.scheduler.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 计费结算结果
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SettlementResult {

    /**
     * 结算类型：DAILY/MONTHLY
     */
    private String settlementType;

    /**
     * 结算日期（日结）或月份（月结）
     */
    private LocalDate settlementDate;

    /**
     * 处理的租户数量
     */
    private int processedTenants;

    /**
     * 生成的账单数量
     */
    private int generatedBills;

    /**
     * 总金额
     */
    private BigDecimal totalAmount;

    /**
     * 结算开始时间
     */
    private LocalDateTime startTime;

    /**
     * 结算结束时间
     */
    private LocalDateTime endTime;

    /**
     * 耗时（毫秒）
     */
    private long durationMs;

    /**
     * 是否成功
     */
    private boolean success;

    /**
     * 错误信息（如果失败）
     */
    private String errorMessage;

    /**
     * 创建成功结果
     */
    public static SettlementResult success(String type, LocalDate date, int tenants, int bills, BigDecimal amount, long durationMs) {
        return SettlementResult.builder()
                .settlementType(type)
                .settlementDate(date)
                .processedTenants(tenants)
                .generatedBills(bills)
                .totalAmount(amount)
                .startTime(LocalDateTime.now().minusNanos(durationMs * 1_000_000))
                .endTime(LocalDateTime.now())
                .durationMs(durationMs)
                .success(true)
                .build();
    }

    /**
     * 创建失败结果
     */
    public static SettlementResult failure(String type, LocalDate date, String errorMessage) {
        return SettlementResult.builder()
                .settlementType(type)
                .settlementDate(date)
                .success(false)
                .errorMessage(errorMessage)
                .endTime(LocalDateTime.now())
                .build();
    }
}
