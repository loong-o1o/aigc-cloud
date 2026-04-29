# AIGC创作平台 - 服务层设计

**版本**: 1.0 | **日期**: 2026-04-24

---

## 一、服务层架构原则

每个微服务内部遵循以下分层结构：

```
Controller/Handler 层   (接收请求，参数校验，响应封装)
        |
Service 层              (业务逻辑编排，事务管理)
        |
Repository/Mapper 层    (数据访问，DB/Redis/MongoDB)
        |
Infrastructure 层       (外部系统集成：MQ、TOS、第三方API)
```

---

## 二、核心服务编排设计

### 2.1 文本创作服务编排（aigc-business）

```
TextCreationService.generateTextStream(request, userCtx)
  |
  +-- 1. QuotaCheckClient.check(userId, tenantId, TEXT, estimatedTokens)
  |       └── 配额不足 → 抛出 QuotaExceededException
  |
  +-- 2. ModelGatewayClient.generateTextStream(unifiedRequest)
  |       └── 返回 Flux<String>（逐Token流）
  |
  +-- 3. 流式处理管道（Reactor操作符链）
  |       ├── .doOnNext(token -> accumulateTokenCount())
  |       ├── .doOnComplete(() -> {
  |       |       saveCreationHistory(userId, result)    // 保存创作历史
  |       |       publishBillingEvent(usage)             // 发布计费事件
  |       |   })
  |       └── .doOnError(e -> recordError(e, taskId))
  |
  +-- 4. 返回 Flux<ServerSentEvent<String>> 给客户端
```

### 2.2 图像创作服务编排（aigc-business + aigc-task）

**提交阶段（aigc-business）**：
```
ImageCreationService.submitTask(request, userCtx)
  |
  +-- 1. QuotaCheckClient.check(userId, tenantId, IMAGE, 1)
  +-- 2. taskId = SnowflakeIdGenerator.nextIdStr()
  +-- 3. TaskClient.createTask(CreateTaskRequest{taskId, type=IMAGE, params})
  |       └── task服务：写入MySQL + 写入Redis(PENDING) + 入队RabbitMQ
  +-- 4. 返回 TaskSubmitResponse{taskId}
```

**处理阶段（aigc-task Worker）**：
```
ImageTaskWorker.processImageTask(message)
  |
  +-- 1. updateTaskStatus(taskId, PROCESSING)
  +-- 2. ModelGatewayClient.submitImageTask(unifiedRequest)
  |       └── 返回 thirdPartyTaskId
  +-- 3. 轮询第三方任务状态（WebClient + Reactor interval）
  |       └── ModelGatewayClient.queryTaskStatus(provider, thirdPartyTaskId)
  +-- 4. 任务完成 → FileStorageClient.upload(imageBytes, taskId)
  +-- 5. updateTaskStatus(taskId, SUCCESS, {fileUrl, thirdPartyTaskId})
  +-- 6. TaskSseService.pushEvent(taskId, SUCCESS_EVENT)
  +-- 7. publishBillingEvent(usage)
```

### 2.3 模型调用服务编排（aigc-model）

```
ModelGatewayServiceImpl.generateTextStream(request)
  |
  +-- 1. ModelRouterService.selectInstance(request.modelId, TEXT)
  |       ├── 查询Redis中模型实例健康状态
  |       ├── 过滤熔断中的实例
  |       └── 按权重选择可用实例
  |
  +-- 2. ModelConfigService.getModelConfig(instanceId)
  |
  +-- 3. ModelAdapterFactory.getAdapter(instance.provider)
  |
  +-- 4. adapter.convertRequest(request, config)
  |       └── 统一参数 → 厂商特定参数（temperature映射、max_tokens映射等）
  |
  +-- 5. WebClient调用第三方API（含Reactor重试策略）
  |       .retryWhen(Retry.backoff(3, Duration.ofSeconds(1))
  |           .filter(e -> isRetryable(e)))
  |       .timeout(Duration.ofSeconds(30))
  |
  +-- 6. adapter.convertResponse(vendorResponse)
  |
  +-- 7. ModelCallLogService.recordCallLog(log)  // 异步，不阻塞主流程
  |
  +-- 8. 返回 Flux<String>
  |
  错误处理：
  +-- onError → Sentinel熔断评估
              → 切换备用模型（fallback）
              → 记录错误日志（原始错误 + 中文优化）
```

### 2.4 计费服务编排（aigc-billing）

```
BillingEventConsumer.consume(BillingEvent event)
  |
  +-- 1. BillingStrategyFactory.getStrategy(event.modelType, event.billingMode)
  +-- 2. strategy.calculate(BillingContext{tokens, count, duration, resolution})
  +-- 3. UsageRecordRepository.save(UsageRecord{userId, tenantId, modelId, usage, cost})
  +-- 4. QuotaService.deductQuota(userId, tenantId, usage)
  +-- 5. 检查配额预警阈值 → 发布配额预警事件（如剩余<20%）

QuotaCheckService.check(userId, tenantId, type, estimatedUsage)
  |
  +-- 1. 查询Redis配额缓存（quota:{tenantId}:{userId}）
  +-- 2. 缓存未命中 → 查询MySQL配额表
  +-- 3. 检查：当前用量 + estimatedUsage <= 配额上限
  +-- 4. 返回 QuotaCheckResult{allowed, remaining, quotaType}
```

---

## 三、跨服务事务处理策略

由于微服务架构不支持分布式事务，采用以下策略保证最终一致性：

### 3.1 计费事件可靠投递
```
模型调用完成
  → 发布计费事件至RabbitMQ（持久化消息）
  → 计费服务消费（幂等处理，基于eventId去重）
  → 消费成功 → ACK
  → 消费失败 → NACK → 重入队（最多3次）→ 进入死信队列 → 告警
```

### 3.2 任务状态最终一致性
```
任务状态以 Redis 为准（实时）
MySQL 为持久化备份（异步写入）
Redis 数据丢失时，从 MySQL 恢复状态
```

### 3.3 文件与任务关联
```
文件上传成功 → 更新任务记录中的fileUrl
文件上传失败 → 任务标记为 FAILED（不影响计费，已记录用量）
```

---

## 四、服务发现与负载均衡

```
所有微服务注册至 Nacos
  服务名规范：aigc-{service-name}
  
Spring Cloud LoadBalancer（替代Ribbon）
  WebClient + @LoadBalanced → 自动负载均衡
  Feign + Nacos → 自动服务发现

健康检查：
  Nacos 心跳检测（默认5秒）
  服务下线时自动从注册表移除
```

---

## 五、配置管理策略

```
Nacos Config 命名空间规划：
  - dev（开发环境）
  - test（测试环境）
  - prod（生产环境）

配置文件规范：
  - aigc-{service-name}-{profile}.yaml
  
动态配置（热加载，无需重启）：
  - 模型路由规则（aigc-model）
  - 限流参数（aigc-gateway）
  - 计费规则（aigc-billing）
  - Feature Flag（aigc-business）

静态配置（需重启生效）：
  - 数据库连接
  - MQ连接
  - 服务端口
```

---

## 六、错误处理统一策略

### 6.1 错误码体系

| 范围 | 模块 | 示例 |
|------|------|------|
| 1000-1999 | 通用错误 | 1001=参数错误, 1002=未认证, 1003=无权限 |
| 2000-2999 | 用户/业务 | 2001=用户不存在, 2002=配额不足 |
| 3000-3999 | 模型服务 | 3001=模型不可用, 3002=参数映射失败, 3003=调用超时 |
| 4000-4999 | 任务服务 | 4001=任务不存在, 4002=任务已取消, 4003=任务超时 |
| 5000-5999 | 计费服务 | 5001=配额超限, 5002=账单生成失败 |
| 6000-6999 | 文件服务 | 6001=上传失败, 6002=文件不存在 |

### 6.2 错误信息双语映射

```java
// 在 aigc-model 服务中维护错误映射表
public class ModelErrorTranslator {
    // 将第三方API原始错误映射为中文友好提示
    String translate(String provider, String rawError, int statusCode);
    // 示例映射：
    // "rate_limit_exceeded" → "当前请求量过大，请稍后重试"
    // "content_policy_violation" → "内容不符合平台规范，请修改后重试"
    // "context_length_exceeded" → "输入内容过长，请缩短后重试"
}
```

### 6.3 全局异常处理（WebFlux）

```java
@Component
public class GlobalExceptionHandler implements WebExceptionHandler {
    Mono<Void> handle(ServerWebExchange exchange, Throwable ex);
    // BizException → 对应业务错误码
    // WebClientResponseException → 3xxx 模型错误
    // TimeoutException → 超时错误
    // 其他 → 500 系统内部错误
}
```
