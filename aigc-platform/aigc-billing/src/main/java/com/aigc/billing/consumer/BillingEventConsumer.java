package com.aigc.billing.consumer;

import com.aigc.base.constants.MqConstants;
import com.aigc.base.enums.BillingMode;
import com.aigc.billing.domain.BillingRule;
import com.aigc.billing.domain.UsageRecord;
import com.aigc.billing.dto.BillingContext;
import com.aigc.billing.dto.BillingEvent;
import com.aigc.billing.mapper.BillingRuleMapper;
import com.aigc.billing.mapper.UsageRecordMapper;
import com.aigc.billing.service.QuotaService;
import com.aigc.billing.strategy.BillingStrategyFactory;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 计费事件消费者
 *
 * <p>消费 RabbitMQ 中的计费事件，执行：
 * <ol>
 *   <li>幂等检查（eventId 去重）</li>
 *   <li>查询计费规则</li>
 *   <li>调用计费策略计算费用</li>
 *   <li>写入用量记录</li>
 *   <li>扣减配额</li>
 *   <li>检查配额预警</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BillingEventConsumer {

    private final BillingStrategyFactory strategyFactory;
    private final BillingRuleMapper billingRuleMapper;
    private final UsageRecordMapper usageRecordMapper;
    private final QuotaService quotaService;

    @RabbitListener(queues = MqConstants.BILLING_EVENT_QUEUE)
    @Transactional
    public void consume(BillingEvent event) {
        log.debug("[BillingEventConsumer] Received event: eventId={}, userId={}, modelId={}",
                event.getEventId(), event.getUserId(), event.getModelId());

        // 1. 幂等检查：同一 eventId 只处理一次
        if (usageRecordMapper.countByEventId(event.getEventId()) > 0) {
            log.warn("[BillingEventConsumer] Duplicate event, skipping: eventId={}", event.getEventId());
            return;
        }

        try {
            // 2. 查询计费规则（优先按 modelId 精确匹配，其次按 modelType 匹配）
            BillingRule rule = findBillingRule(event.getModelId(),
                    event.getModelType() != null ? event.getModelType().name() : null);

            // 3. 构建计费上下文
            BillingMode billingMode = rule != null ? BillingMode.valueOf(rule.getBillingMode())
                    : (event.getBillingMode() != null ? event.getBillingMode() : BillingMode.COUNT);

            BillingContext context = BillingContext.builder()
                    .modelId(event.getModelId())
                    .modelType(event.getModelType())
                    .billingMode(billingMode)
                    .inputTokens(event.getInputTokens())
                    .outputTokens(event.getOutputTokens())
                    .callCount(event.getCallCount() != null ? event.getCallCount() : 1)
                    .resourceUsage(event.getResourceUsage())
                    .inputTokenPrice(rule != null ? rule.getInputTokenPrice() : BigDecimal.ZERO)
                    .outputTokenPrice(rule != null ? rule.getOutputTokenPrice() : BigDecimal.ZERO)
                    .callPrice(rule != null ? rule.getCallPrice() : BigDecimal.ZERO)
                    .resourcePrice(rule != null ? rule.getResourcePrice() : BigDecimal.ZERO)
                    .build();

            // 4. 计算费用
            BigDecimal cost = strategyFactory.getStrategy(billingMode).calculate(context);

            // 5. 写入用量记录
            UsageRecord record = new UsageRecord();
            record.setUserId(event.getUserId());
            record.setTenantId(event.getTenantId());
            record.setModelId(event.getModelId());
            record.setModelType(event.getModelType() != null ? event.getModelType().name() : null);
            record.setBillingMode(billingMode.name());
            record.setInputTokens(event.getInputTokens());
            record.setOutputTokens(event.getOutputTokens());
            record.setCallCount(event.getCallCount() != null ? event.getCallCount() : 1);
            record.setResourceUsage(event.getResourceUsage());
            record.setCost(cost);
            record.setTaskId(event.getTaskId());
            record.setTraceId(event.getTraceId());
            record.setBillingDate(LocalDate.now());
            record.setEventId(event.getEventId());
            usageRecordMapper.insert(record);

            // 6. 扣减配额（异步，不影响主流程）
            long tokenUsage = (event.getInputTokens() != null ? event.getInputTokens() : 0)
                    + (event.getOutputTokens() != null ? event.getOutputTokens() : 0);
            quotaService.deductQuota(event.getUserId(), event.getTenantId(),
                    event.getModelType(), tokenUsage, event.getCallCount() != null ? event.getCallCount() : 1);

            log.info("[BillingEventConsumer] Billing processed: eventId={}, cost={}, userId={}",
                    event.getEventId(), cost, event.getUserId());

        } catch (Exception e) {
            log.error("[BillingEventConsumer] Failed to process billing event: eventId={}",
                    event.getEventId(), e);
            throw e; // 重新抛出，触发 NACK 重试
        }
    }

    /**
     * 查询计费规则（优先 modelId 精确匹配）
     */
    private BillingRule findBillingRule(String modelId, String modelType) {
        // 先按 modelId 精确匹配
        if (modelId != null) {
            BillingRule rule = billingRuleMapper.selectOne(
                    new LambdaQueryWrapper<BillingRule>()
                            .eq(BillingRule::getModelId, modelId)
                            .eq(BillingRule::getIsEnabled, 1)
                            .eq(BillingRule::getDeleted, 0)
                            .last("LIMIT 1")
            );
            if (rule != null) return rule;
        }

        // 再按 modelType 匹配
        if (modelType != null) {
            return billingRuleMapper.selectOne(
                    new LambdaQueryWrapper<BillingRule>()
                            .isNull(BillingRule::getModelId)
                            .eq(BillingRule::getModelType, modelType)
                            .eq(BillingRule::getIsEnabled, 1)
                            .eq(BillingRule::getDeleted, 0)
                            .last("LIMIT 1")
            );
        }

        return null;
    }
}
