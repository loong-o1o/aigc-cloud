# U7: aigc-billing 代码生成计划

**单元**: aigc-billing（计费统计服务）  
**日期**: 2026-04-27  
**关联故事**: US-002、US-010、US-013  
**依赖**: U1(aigc-base)、U2(aigc-common-tools)

---

## 代码位置
- **应用代码**: `aigc-platform/aigc-billing/src/main/java/com/aigc/billing/`
- **配置文件**: `aigc-platform/aigc-billing/src/main/resources/`
- **测试代码**: `aigc-platform/aigc-billing/src/test/java/com/aigc/billing/`
- **文档**: `aidlc-docs/construction/aigc-billing/code/`

---

## 执行步骤

- [x] Step 1: 创建 aigc-billing 模块 POM
- [x] Step 2: 创建主启动类（AigcBillingApplication.java）
- [x] Step 3: 创建计费相关实体（UsageRecord、QuotaConfig、BillingRule）+ Mapper
- [x] Step 4: 创建 BillingStrategy 接口 + 三种策略实现（Token/次数/资源）
- [x] Step 5: 创建 BillingStrategyFactory
- [x] Step 6: 创建 BillingEventConsumer（RabbitMQ 计费事件消费者）
- [x] Step 7: 创建 QuotaService（配额管理 + Redis 缓存）
- [x] Step 8: 创建 QuotaCheckService（调用前配额校验）
- [x] Step 9: 创建 BillingService（账单查询 + 用量明细）
- [x] Step 10: 创建 BillingController（对外 REST API）
- [x] Step 11: 创建 RabbitMQ 配置（计费事件消费者配置）
- [x] Step 12: 创建 application.yml + bootstrap.yml
- [x] Step 13: 创建 MySQL Schema（usage_record、quota_config、billing_rule）
- [x] Step 14: 创建单元测试（BillingStrategyTest、QuotaServiceTest）
- [x] Step 15: 生成代码摘要文档（code-summary.md）
