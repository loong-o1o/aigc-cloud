# U5: aigc-task - 功能设计

**单元**: aigc-task（任务调度服务）  
**类型**: 独立微服务，Spring Boot 3.x + Spring WebFlux（Netty）  
**端口**: 8083  
**日期**: 2026-04-27  
**关联故事**: US-005、US-006、US-007、US-008、US-012

---

## 核心职责

aigc-task 管理所有异步 AI 生成任务的完整生命周期：

1. **任务创建**：生成全局唯一 taskId（雪花算法），写入 MySQL + Redis，入队 RabbitMQ
2. **状态机管理**：PENDING → PROCESSING → SUCCESS / FAILED / TIMEOUT
3. **SSE 推送**：通过 `Sinks.Many` 实时推送任务状态变更给客户端
4. **Worker 消费**：从 RabbitMQ 消费任务，调用 aigc-model，处理结果
5. **错误记录**：双语错误记录（原始错误 + 中文友好提示）
6. **任务取消**：支持用户主动取消进行中的任务

---

## 业务逻辑模型

### 1. 任务状态机

```
                    createTask()
                        |
                        v
                    [PENDING]
                        |
                   Worker 拉取
                        |
                        v
                  [PROCESSING]
                   /    |    \
          成功完成  超时   失败
             |      |      |
             v      v      v
         [SUCCESS] [TIMEOUT] [FAILED]
         (终态)    (终态)    (终态)

状态转换规则：
  PENDING → PROCESSING：Worker 开始处理时
  PROCESSING → SUCCESS：任务完成，结果已存储
  PROCESSING → FAILED：调用失败，错误已记录
  PROCESSING → TIMEOUT：超过超时时间未完成
  任何状态 → CANCELLED：用户主动取消（仅 PENDING/PROCESSING 可取消）
```

### 2. 任务创建流程

```
TaskService.createTask(CreateTaskRequest)
    |
    +-- 1. 生成 taskId = SnowflakeIdGenerator.nextIdStr()
    |
    +-- 2. 写入 Redis（实时状态存储）
    |       Key: "task:{taskId}"
    |       Value: Hash { status=PENDING, userId, tenantId, taskType, createTime }
    |       TTL: 24小时
    |
    +-- 3. 写入 MySQL（持久化备份，异步）
    |       根据 taskType 写入对应分表：
    |       task_image / task_video / task_audio / task_text
    |
    +-- 4. 发布到 RabbitMQ
    |       Exchange: aigc.task.exchange（Direct）
    |       RoutingKey: task.{taskType}（如 task.image）
    |       消息体: TaskMessage { taskId, taskType, params, userId, tenantId, traceId }
    |       消息持久化: deliveryMode=2
    |
    +-- 5. 返回 taskId
```

### 3. SSE 订阅与推送

```
TaskSseService.subscribe(taskId, userId)
    |
    +-- 1. 校验 taskId 归属（防止越权查看他人任务）
    |
    +-- 2. 查询当前任务状态（Redis）
    |       若任务已完成（终态）→ 直接推送最终状态，关闭连接
    |
    +-- 3. 创建或复用 Sinks.Many<ServerSentEvent>
    |       Key: "sse:{taskId}"
    |       若已存在 Sink → 复用（支持多端订阅同一任务）
    |
    +-- 4. 返回 Flux<ServerSentEvent<TaskStatusEvent>>
    |       包含心跳事件（每30秒发送一次，防止连接超时）
    |
    +-- 5. 连接断开时清理 Sink（若无其他订阅者）

TaskSseService.pushEvent(taskId, TaskStatusEvent)
    |
    +-- 1. 查找 taskId 对应的 Sink
    |       若不存在（无人订阅）→ 仅更新 Redis 状态，不推送
    |
    +-- 2. sink.tryEmitNext(ServerSentEvent.builder()
    |           .event(event.getStatus())
    |           .data(event)
    |           .build())
    |
    +-- 3. 若为终态（SUCCESS/FAILED/TIMEOUT/CANCELLED）
    |       → sink.tryEmitComplete()（关闭 SSE 连接）
    |       → 清理 Sink Map
```

### 4. Worker 处理流程（以图像任务为例）

```
ImageTaskWorker.processImageTask(ImageTaskMessage message)
    |
    +-- 1. 更新任务状态: PENDING → PROCESSING
    |       Redis: HSET task:{taskId} status PROCESSING
    |       推送 SSE 事件: { status: PROCESSING, progress: 0 }
    |
    +-- 2. 调用 aigc-model 服务
    |       ModelGatewayClient.submitImageTask(UnifiedImageRequest)
    |       → 返回 thirdPartyTaskId
    |
    +-- 3. 轮询第三方任务状态（Reactor interval）
    |       每5秒查询一次，最多查询 60 次（5分钟超时）
    |       Flux.interval(Duration.ofSeconds(5))
    |           .take(60)
    |           .flatMap(i -> ModelGatewayClient.queryTaskStatus(provider, thirdPartyTaskId))
    |           .takeUntil(status -> isTerminal(status))
    |
    +-- 4a. 任务成功:
    |       → FileStorageClient.upload(imageBytes, taskId)（上传到 TOS）
    |       → 更新 Redis: status=SUCCESS, fileUrl=xxx
    |       → 更新 MySQL: status=SUCCESS, file_url=xxx, third_party_task_id=xxx
    |       → 推送 SSE: { status: SUCCESS, fileUrl: xxx, progress: 100 }
    |       → 发布计费事件到 RabbitMQ
    |
    +-- 4b. 任务失败:
    |       → TaskErrorRecorder.recordError(taskId, rawError, friendlyError)
    |       → 更新 Redis: status=FAILED
    |       → 更新 MySQL: status=FAILED, error_message=xxx
    |       → 推送 SSE: { status: FAILED, errorMessage: xxx }
    |
    +-- 4c. 轮询超时（60次未完成）:
    |       → 更新状态为 TIMEOUT
    |       → 推送 SSE: { status: TIMEOUT }
    |
    +-- 5. 消息 ACK（成功/失败都 ACK，避免重复消费）
    |       失败时发送到死信队列（DLQ）供人工处理
```

### 5. 任务取消流程

```
TaskService.cancelTask(taskId, userId)
    |
    +-- 1. 查询任务状态（Redis）
    |       若已是终态（SUCCESS/FAILED/TIMEOUT）→ 返回错误（无法取消）
    |
    +-- 2. 校验任务归属（userId 匹配）
    |
    +-- 3. 更新 Redis: status=CANCELLED
    |
    +-- 4. 更新 MySQL: status=CANCELLED（异步）
    |
    +-- 5. 推送 SSE: { status: CANCELLED }
    |
    +-- 6. 向 RabbitMQ 发送取消信号（若任务在队列中）
            Worker 消费时检查 Redis 状态，若为 CANCELLED 则跳过处理
```

### 6. RabbitMQ 队列设计

```
Exchange: aigc.task.exchange（Direct Exchange，持久化）

队列:
  aigc.task.image（图像任务队列）
    RoutingKey: task.image
    x-message-ttl: 3600000（1小时，超时进入 DLQ）
    x-dead-letter-exchange: aigc.task.dlx
    x-dead-letter-routing-key: dlq.image

  aigc.task.video（视频任务队列）
    RoutingKey: task.video
    x-message-ttl: 7200000（2小时）
    x-dead-letter-exchange: aigc.task.dlx

  aigc.task.audio（音频任务队列）
    RoutingKey: task.audio
    x-message-ttl: 1800000（30分钟）
    x-dead-letter-exchange: aigc.task.dlx

死信交换机: aigc.task.dlx（Direct Exchange）
死信队列: aigc.task.dlq（统一死信队列，人工处理）
```

---

## 数据库设计

### MySQL 表（分表设计）

**task_image（图像任务表）**:
```sql
id              BIGINT PK
task_id         VARCHAR(32) UNIQUE  -- 雪花算法生成的任务ID
user_id         BIGINT
tenant_id       BIGINT
status          VARCHAR(16)         -- PENDING/PROCESSING/SUCCESS/FAILED/TIMEOUT/CANCELLED
model_id        VARCHAR(64)
prompt          TEXT
width           INT
height          INT
n               INT
style           VARCHAR(64)
file_url        VARCHAR(512)        -- 生成结果文件URL（成功时）
third_party_task_id VARCHAR(128)    -- 第三方任务ID（用于运维排查）
error_message   TEXT                -- 中文友好错误提示
raw_error       TEXT                -- 原始错误（运维用）
trace_id        VARCHAR(32)
created_at      DATETIME
updated_at      DATETIME
deleted         TINYINT(1)
```

**task_video / task_audio** 结构类似，字段根据业务调整。

### Redis 数据结构

```
Key: task:{taskId}（Hash）
Fields:
  status: PENDING/PROCESSING/SUCCESS/FAILED/TIMEOUT/CANCELLED
  userId: Long
  tenantId: Long
  taskType: IMAGE/VIDEO/AUDIO
  fileUrl: String（成功时）
  errorMessage: String（失败时）
  progress: Integer（0-100）
  thirdPartyTaskId: String
  createTime: Long（时间戳）
TTL: 24小时
```

---

## 关键设计决策

1. **Sinks.Many 多播**：同一 taskId 支持多个 SSE 订阅者（如多端同时查看），Sink 使用 `multicast().onBackpressureBuffer()`
2. **Redis 为主，MySQL 为备**：任务状态以 Redis 为准（实时），MySQL 异步写入（持久化），Redis 丢失时从 MySQL 恢复
3. **Worker 幂等处理**：消费前检查 Redis 状态，若已是终态则直接 ACK 跳过，防止重复处理
4. **心跳防超时**：SSE 连接每30秒发送 comment 心跳，防止 Nginx/LB 因空闲超时断开连接
5. **取消信号通过 Redis**：Worker 在每个关键步骤前检查 Redis 中的任务状态，若为 CANCELLED 则中止处理
