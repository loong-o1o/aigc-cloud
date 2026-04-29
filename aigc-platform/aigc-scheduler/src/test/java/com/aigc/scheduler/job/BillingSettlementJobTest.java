package com.aigc.scheduler.job;

import com.aigc.base.result.Result;
import com.aigc.scheduler.client.BillingClient;
import com.aigc.scheduler.dto.SettlementResult;
import com.aigc.scheduler.service.DistributedLockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * 计费结算任务单元测试
 *
 * @author AIGC Platform
 * @since 1.0.0
 */
@ExtendWith(MockitoExtension.class)
class BillingSettlementJobTest {

    @Mock
    private BillingClient billingClient;

    @Mock
    private DistributedLockService lockService;

    @InjectMocks
    private BillingSettlementJob billingSettlementJob;

    @BeforeEach
    void setUp() {
        // 默认锁获取成功
        when(lockService.executeWithLock(anyString(), any(Runnable.class)))
                .thenAnswer(invocation -> {
                    Runnable task = invocation.getArgument(1);
                    task.run();
                    return true;
                });

        when(lockService.executeWithLock(anyString(), anyInt(), any(Runnable.class)))
                .thenAnswer(invocation -> {
                    Runnable task = invocation.getArgument(2);
                    task.run();
                    return true;
                });
    }

    @Test
    @DisplayName("日结算 - 成功执行")
    void dailySettlement_Success() {
        // Given
        LocalDate yesterday = LocalDate.now().minusDays(1);
        SettlementResult settlementResult = SettlementResult.success(
                "DAILY", yesterday, 10, 10, new BigDecimal("1000.00"), 5000L);
        when(billingClient.executeDailySettlement(any(LocalDate.class)))
                .thenReturn(Result.success(settlementResult));

        // When
        billingSettlementJob.dailySettlement(null);

        // Then
        verify(billingClient).executeDailySettlement(yesterday);
        verify(lockService).executeWithLock(contains("daily-settlement"), anyInt(), any(Runnable.class));
    }

    @Test
    @DisplayName("日结算 - 指定日期参数")
    void dailySettlement_WithDateParam() {
        // Given
        String dateParam = "2026-04-20";
        LocalDate specifiedDate = LocalDate.parse(dateParam);
        SettlementResult settlementResult = SettlementResult.success(
                "DAILY", specifiedDate, 5, 5, new BigDecimal("500.00"), 3000L);
        when(billingClient.executeDailySettlement(specifiedDate))
                .thenReturn(Result.success(settlementResult));

        // When
        billingSettlementJob.dailySettlement(dateParam);

        // Then
        verify(billingClient).executeDailySettlement(specifiedDate);
    }

    @Test
    @DisplayName("日结算 - 锁被占用时跳过")
    void dailySettlement_SkipWhenLockHeld() {
        // Given
        when(lockService.executeWithLock(anyString(), anyInt(), any(Runnable.class)))
                .thenReturn(false);

        // When
        billingSettlementJob.dailySettlement(null);

        // Then
        verify(billingClient, never()).executeDailySettlement(any());
    }

    @Test
    @DisplayName("月结算 - 成功执行")
    void monthlySettlement_Success() {
        // Given
        LocalDate lastMonth = LocalDate.now().minusMonths(1);
        SettlementResult settlementResult = SettlementResult.success(
                "MONTHLY", lastMonth.withDayOfMonth(1), 20, 20, new BigDecimal("50000.00"), 10000L);
        when(billingClient.executeMonthlySettlement(lastMonth.getYear(), lastMonth.getMonthValue()))
                .thenReturn(Result.success(settlementResult));

        // When
        billingSettlementJob.monthlySettlement(null);

        // Then
        verify(billingClient).executeMonthlySettlement(lastMonth.getYear(), lastMonth.getMonthValue());
    }

    @Test
    @DisplayName("月结算 - 指定年月参数")
    void monthlySettlement_WithYearMonthParam() {
        // Given
        String yearMonthParam = "2026-03";
        SettlementResult settlementResult = SettlementResult.success(
                "MONTHLY", LocalDate.of(2026, 3, 1), 15, 15, new BigDecimal("30000.00"), 8000L);
        when(billingClient.executeMonthlySettlement(2026, 3))
                .thenReturn(Result.success(settlementResult));

        // When
        billingSettlementJob.monthlySettlement(yearMonthParam);

        // Then
        verify(billingClient).executeMonthlySettlement(2026, 3);
    }

    @Test
    @DisplayName("配额重置 - 成功执行")
    void resetPeriodQuota_Success() {
        // Given
        when(billingClient.resetPeriodQuota()).thenReturn(Result.success(100));

        // When
        billingSettlementJob.resetPeriodQuota(null);

        // Then
        verify(billingClient).resetPeriodQuota();
    }

    @Test
    @DisplayName("配额重置 - 服务调用失败")
    void resetPeriodQuota_ServiceFailure() {
        // Given
        when(billingClient.resetPeriodQuota()).thenReturn(Result.fail(500, "服务不可用"));

        // When
        billingSettlementJob.resetPeriodQuota(null);

        // Then
        verify(billingClient).resetPeriodQuota();
    }
}
