package com.aigc.billing.service;

import com.aigc.base.result.PageResult;
import com.aigc.billing.domain.UsageRecord;
import com.aigc.billing.dto.QuotaCheckResult;
import com.aigc.billing.dto.QuotaStatus;
import com.aigc.billing.mapper.UsageRecordMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 计费查询服务
 *
 * <p>提供账单查询、用量明细、配额状态等查询接口。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BillingService {

    private final UsageRecordMapper usageRecordMapper;
    private final QuotaService quotaService;
    private final QuotaCheckService quotaCheckService;

    /**
     * 分页查询用量记录
     */
    public PageResult<UsageRecord> queryUsageRecords(Long userId, Long tenantId,
                                                      LocalDate startDate, LocalDate endDate,
                                                      int pageNum, int pageSize) {
        IPage<UsageRecord> page = usageRecordMapper.selectPage(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<UsageRecord>()
                        .eq(UsageRecord::getUserId, userId)
                        .eq(UsageRecord::getTenantId, tenantId)
                        .ge(startDate != null, UsageRecord::getBillingDate, startDate)
                        .le(endDate != null, UsageRecord::getBillingDate, endDate)
                        .eq(UsageRecord::getDeleted, 0)
                        .orderByDesc(UsageRecord::getCreateTime)
        );

        return PageResult.of(pageNum, pageSize, page.getTotal(), page.getRecords());
    }

    /**
     * 按模型类型汇总用量（用于账单展示）
     */
    public List<Map<String, Object>> sumUsageByModelType(Long userId, Long tenantId,
                                                          LocalDate startDate, LocalDate endDate) {
        return usageRecordMapper.sumByUserAndDateRange(userId, tenantId, startDate, endDate);
    }

    /**
     * 获取配额状态
     */
    public QuotaStatus getQuotaStatus(Long userId, Long tenantId) {
        return quotaService.getQuotaStatus(userId, tenantId, null);
    }

    /**
     * 配额校验（供 aigc-business 调用前检查）
     */
    public QuotaCheckResult checkQuota(Long userId, Long tenantId,
                                        String modelType, int estimatedTokens) {
        com.aigc.base.enums.ModelType type = null;
        if (modelType != null) {
            try { type = com.aigc.base.enums.ModelType.valueOf(modelType); } catch (Exception ignored) {}
        }
        return quotaCheckService.check(userId, tenantId, type, estimatedTokens, 1);
    }
}
