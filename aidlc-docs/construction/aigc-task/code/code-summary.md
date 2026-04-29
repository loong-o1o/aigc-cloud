# U5: aigc-task 代码生成摘要

**日期**: 2026-04-27 | **状态**: 完成

---

## 生成文件清单

### 项目结构
- `aigc-task/pom.xml` — 模块 POM（WebFlux、AMQP、MySQL、Redis、Nacos）

### 启动类
- `AigcTaskApplication.java`

### DTO / 枚举
- `enums/TaskType.java` — 任务类型（IMAGE/VIDEO/AUDIO）
- `dto/CreateTaskRequest.java` — 创建任务请求
- `dto/TaskStatusEvent.java` — SSE 推送事件体
- `dto/TaskStatusResponse.java` — 任务状态查询响应
- `dto/TaskMessage.java` — RabbitMQ 消息体（含幂等键）

### 领域模型 + Mapper
- `domain/TaskImage.java` + `mapper/TaskImageMapper.java`
- `domain/TaskVideo.java` + `mapper/TaskVideoMapper.java`
- `domain/TaskAudio.java` + `mapper/TaskAudioMapper.java`

### 核心服务
- `service/TaskService.java` — 任务 CRUD + 状态机（Redis 主 + MySQL 备）
- `service/TaskSseService.java` — SSE 推送（Sinks.Many 多播 + 心跳 + 自动关闭）
- `service/TaskPublisher.java` — RabbitMQ 消息发布
- `service/TaskErrorRecorder.java` — 双语错误记录

### Worker（RabbitMQ 消费者）
- `worker/ImageTaskWorker.java` — 图像任务（提交→轮询→上传→推送，含取消检查）
- `worker/VideoTaskWorker.java` — 视频任务（最长2小时轮询）
- `worker/AudioTaskWorker.java` — 音频任务（TTS 同步调用）

### 客户端
- `client/ModelGatewayClient.java` — 调用 aigc-model 的 WebClient 封装
- `client/dto/TaskStatusDto.java`

### 配置
- `config/RabbitMqConfig.java` — Exchange/Queue/DLQ 声明 + 手动 ACK 容器工厂

### Controller
- `controller/TaskController.java` — REST API（创建/查询/SSE订阅/取消）

### 数据库
- `resources/db/migration/V1__create_task_tables.sql` — 三张任务分表

### 配置文件
- `resources/application.yml` — MySQL/Redis/RabbitMQ/Nacos 完整配置
- `resources/bootstrap.yml`

### 测试
- `TaskSseServiceTest.java` — SSE 服务测试（4个用例）

---

## 关键设计决策

1. **Sinks.Many 多播**：同一 taskId 支持多端订阅，`onBackpressureBuffer(256)` 防止背压丢事件
2. **心跳防超时**：每30秒发送 SSE comment 心跳，防止 Nginx/LB 因空闲超时断开长连接
3. **Redis 主 + MySQL 备**：状态以 Redis 为准（毫秒级读写），MySQL 异步写入（持久化），Redis 丢失时从 MySQL 恢复
4. **Worker 幂等**：消费前检查 Redis 状态，已是终态则直接 ACK 跳过，防止重复处理
5. **取消信号通过 Redis**：Worker 在每个关键步骤前检查 Redis 状态，若为 CANCELLED 则中止
6. **手动 ACK**：Worker 使用手动 ACK，处理失败时 NACK 进入死信队列，避免消息丢失
7. **任务分表**：IMAGE/VIDEO/AUDIO 各自独立表，字段针对各类型优化，避免大表性能问题
