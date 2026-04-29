# U7: aigc-billing 代码生成摘要

**日期**: 2026-04-27 | **状态**: 完成

---

## 生成文件清单

### 项目结构
- `aigc-billing/pom.xml` — 模块 POM（Spring MVC、AMQP、MySQL、Redis）

### 启动类
- `AigcBillingApplication.java`

### 领域模型 + Mapper
- `domain/UsageRecord.java` — 用量记录（含 eventId 幂等键）
- `domain/QuotaConfig.java` — 配额配置（多维度：Token/次数，多周期：日/月/总量）
- `domain/BillingRule.java` — 计费规则（modelId 精确匹配 + modelType 兜底）
- `mapper/UsageRecordMapper.java` — 含按日期范围汇总查询、幂等检查
- `mapper/QuotaConfigMapper.java`
- `mapper/BillingRuleMapper.java`

### 计费策略（策略模式）
- `strategy/BillingStrategy.java` — 策略接口
- `strategy/BillingStrategyFactory.java` — Spring 自动注入，按 BillingMode 获取
- `strategy/impl/TokenBillingStrategy.java` — Token 计费（输入/输出分别定价）
- `strategy/impl/CountBillingStrategy.java` — 次数计费（支持批量）
- `strategy/impl/ResourceBillingStrategy.java` — 资源消耗计费（视频/音频）

### 核心服务
- `consumer/BillingEventConsumer.java` — RabbitMQ 消费者（幂等 + 规则查询 + 计费 + 扣配额）
- `service/QuotaService.java` — 配额管理（查询/扣减/分配/重置/预警）
- `service/QuotaCheckService.java` — 调用前配额校验（Token + 次数双重检查）
- `service/BillingService.java` — 账单查询 + 用量汇总

### DTO
- `dto/BillingEvent.java` — 计费事件（RabbitMQ 消息体）
- `dto/BillingContext.java` — 计费上下文（传给策略）
- `dto/QuotaStatus.java` — 配额状态（含剩余量、使用率计算）
- `dto/QuotaCheckResult.java` — 配额检查结果

### Controller
- `controller/BillingController.java` — C端/内部/管理员三类接口

### 配置
- `config/RabbitMqConfig.java` — 计费事件队列声明

### 数据库
- `resources/db/migration/V1__create_billing_tables.sql` — 三张表 + 初始计费规则数据

### 配置文件
- `resources/application.yml` + `bootstrap.yml`

### 测试
- `BillingStrategyTest.java` — 计费策略测试（6个用例，覆盖三种策略 + 工厂）

---

## 关键设计决策

1. **eventId 幂等**：消费前检查 `usage_record.event_id`，同一事件只处理一次，防止重复计费
2. **策略模式**：三种计费策略独立实现，工厂自动注入，新增计费模式只需实现接口
3. **规则优先级**：modelId 精确匹配 > modelType 兜底，灵活支持模型级和类型级定价
4. **配额多维度**：Token 数 + 调用次数双重限制，支持 ALL/TEXT/IMAGE/AUDIO/VIDEO 分类配额
5. **预警机制**：扣减配额后检查使用率，超过阈值（默认80%）记录警告日志（可扩展为通知）
6. **子账户隔离**：parentUserId 字段支持父子账户配额关系，子账户用量计入父账户
