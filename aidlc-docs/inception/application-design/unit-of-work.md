# AIGC创作平台 - 工作单元定义

**版本**: 1.0 | **日期**: 2026-04-24

---

## 项目代码组织结构

采用 **Maven 多模块单仓库（Monorepo）** 结构，所有服务在同一 Git 仓库中管理，独立部署。

```
aigc-platform/                          # 根目录（父POM）
├── pom.xml                             # 父POM（依赖版本管理）
│
├── aigc-base/                          # 工作单元 U1：基础模块
│   └── src/main/java/com/aigc/base/
│
├── aigc-common-tools/                  # 工作单元 U2：工具模块
│   └── src/main/java/com/aigc/tools/
│
├── aigc-gateway/                       # 工作单元 U3：API网关
│   └── src/main/java/com/aigc/gateway/
│
├── aigc-model/                         # 工作单元 U4：模型管理服务
│   └── src/main/java/com/aigc/model/
│
├── aigc-task/                          # 工作单元 U5：任务调度服务
│   └── src/main/java/com/aigc/task/
│
├── aigc-file/                          # 工作单元 U6：文件存储服务
│   └── src/main/java/com/aigc/file/
│
├── aigc-billing/                       # 工作单元 U7：计费统计服务
│   └── src/main/java/com/aigc/billing/
│
├── aigc-business/                      # 工作单元 U8：业务服务
│   └── src/main/java/com/aigc/business/
│
├── aigc-admin/                         # 工作单元 U9：管理后台服务
│   └── src/main/java/com/aigc/admin/
│
└── aigc-scheduler/                     # 工作单元 U10：定时任务服务
    └── src/main/java/com/aigc/scheduler/
```

---

## 工作单元详细定义

### U1：aigc-base（基础模块）

| 属性 | 描述 |
|------|------|
| **类型** | Maven公共模块（非独立服务） |
| **优先级** | P0（最高，所有服务依赖） |
| **开发顺序** | 第1个 |
| **预计复杂度** | 中等 |

**交付内容**：
- `Result<T>` 统一响应体 + 错误码枚举
- `BaseEntity` / `BaseTenantEntity` / `BasePageQuery`
- `BizException` 及各模块子类
- `TenantContext` / `UserContext`（ThreadLocal实现）
- MyBatis-Plus 公共配置（分页、逻辑删除、自动填充）
- Redis 序列化配置
- Jackson 全局配置
- 领域事件基类 + `EventPublisher`
- 公共常量与枚举（`TaskStatus`、`ModelType`、`BillingMode`等）
- WebFlux 全局异常处理器

**关联用户故事**：所有故事（基础设施）

---

### U2：aigc-common-tools（工具模块）

| 属性 | 描述 |
|------|------|
| **类型** | Maven公共模块（非独立服务） |
| **优先级** | P0（最高，所有服务依赖） |
| **开发顺序** | 第2个（与U1并行） |
| **预计复杂度** | 低 |

**交付内容**：
- `SnowflakeIdGenerator`（雪花算法ID生成）
- `CryptoUtils`（AES/RSA/MD5/SHA256）
- `JwtUtils`（Token生成与解析）
- `JsonUtils`（Jackson封装）
- `DateTimeUtils`（时区处理）
- `FileTypeUtils`（MIME类型检测）
- 自定义校验注解（手机号、邮箱等）

**关联用户故事**：所有故事（基础设施）

---

### U3：aigc-gateway（API网关）

| 属性 | 描述 |
|------|------|
| **类型** | 独立微服务 |
| **优先级** | P1 |
| **开发顺序** | 第3个（依赖U1、U2） |
| **预计复杂度** | 中等 |
| **端口** | 8080 |

**交付内容**：
- Spring Cloud Gateway 路由配置（所有下游服务路由规则）
- `GatewayAuthFilter`（JWT验证全局过滤器）
- `RateLimitFilter`（Redis限流过滤器）
- 跨域配置（CORS）
- 黑名单IP过滤
- TraceId 注入过滤器
- Nacos 服务发现配置

**关联用户故事**：US-001（认证）、所有需要API访问的故事

---

### U4：aigc-model（模型管理服务）

| 属性 | 描述 |
|------|------|
| **类型** | 独立微服务（WebFlux/Netty） |
| **优先级** | P1（核心能力） |
| **开发顺序** | 第4个（依赖U1、U2） |
| **预计复杂度** | 高（核心痛点所在） |
| **端口** | 8082 |

**交付内容**：
- `ModelGatewayService` 统一调用接口实现
- `ModelAdapter` 接口 + 各厂商适配器：
  - `VolcEngineAdapter`（火山引擎：豆包文本/图像/视频/TTS）
  - `AliyunAdapter`（阿里云：通义万相图像）
  - `OpenAIAdapter`（OpenAI兼容接口）
  - `PrivateModelAdapter`（自托管模型）
- `ModelAdapterFactory`（适配器注册与获取）
- `ModelRouterService`（权重路由 + 健康优先）
- `ModelConfigService`（配置CRUD + Nacos热发布）
- `ModelCallLogService`（MongoDB调用日志）
- `ModelErrorTranslator`（错误双语映射）
- WebClient 连接池配置（`ConnectionProvider`）
- Sentinel 熔断规则配置
- 参数映射规则引擎（JSON配置驱动）
- MySQL Schema：`model_config`、`model_version`、`param_mapping`
- MongoDB Collection：`model_call_log`、`model_error_log`

**关联用户故事**：US-003、US-005、US-007、US-008、US-011

---

### U5：aigc-task（任务调度服务）

| 属性 | 描述 |
|------|------|
| **类型** | 独立微服务（WebFlux/Netty） |
| **优先级** | P2 |
| **开发顺序** | 第5个（依赖U1、U2、U4） |
| **预计复杂度** | 高（SSE + 状态机 + MQ） |
| **端口** | 8083 |

**交付内容**：
- `TaskService`（任务CRUD + 状态机）
- `TaskSseService`（SSE Sink管理，`Sinks.Many`）
- `TaskWorker`（RabbitMQ消费者：图像/视频/音频）
- `TaskErrorRecorder`（双语错误记录）
- 任务状态机实现（`PENDING→PROCESSING→SUCCESS/FAILED/TIMEOUT`）
- Redis 任务状态存储（`task:{taskId}` Hash）
- RabbitMQ Exchange/Queue 定义（含优先级队列、死信队列）
- MySQL Schema：`task_text`、`task_image`、`task_audio`、`task_video`（分表）
- SSE 重连与状态补发逻辑

**关联用户故事**：US-005、US-006、US-007、US-008、US-012

---

### U6：aigc-file（文件存储服务）

| 属性 | 描述 |
|------|------|
| **类型** | 独立微服务（Spring MVC） |
| **优先级** | P2 |
| **开发顺序** | 第6个（依赖U1、U2，与U5并行） |
| **预计复杂度** | 低 |
| **端口** | 8085 |

**交付内容**：
- `FileStorageService`（上传/下载/删除/查询）
- `TosClientWrapper`（火山云TOS SDK封装）
- 预签名URL生成（含有效期配置）
- 文件元数据管理
- MySQL Schema：`file_metadata`

**关联用户故事**：US-005、US-007、US-008、US-009

---

### U7：aigc-billing（计费统计服务）

| 属性 | 描述 |
|------|------|
| **类型** | 独立微服务（Spring MVC） |
| **优先级** | P2 |
| **开发顺序** | 第7个（依赖U1、U2，与U5/U6并行） |
| **预计复杂度** | 高（多策略计费 + 多租户） |
| **端口** | 8084 |

**交付内容**：
- `BillingService`（计费事件消费 + 账单生成）
- `BillingStrategyFactory` + 三种策略实现
- `QuotaService`（配额管理 + 子账户分配）
- `QuotaCheckService`（调用前配额校验）
- RabbitMQ 计费事件消费者
- MySQL Schema：`usage_record`、`bill_daily`、`bill_monthly`、`quota_config`、`billing_rule`
- Redis 配额缓存（`quota:{tenantId}:{userId}`）

**关联用户故事**：US-002、US-010、US-013

---

### U8：aigc-business（业务服务）

| 属性 | 描述 |
|------|------|
| **类型** | 独立微服务（WebFlux/Netty） |
| **优先级** | P3（依赖U4、U5、U6、U7） |
| **开发顺序** | 第8个 |
| **预计复杂度** | 高（业务编排 + SSE + 多模态） |
| **端口** | 8081 |

**交付内容**：
- 文本/图像/音频/视频创作 Controller + Service
- 用户注册/登录/个人信息 Controller + Service
- 作品库管理 Controller + Service
- 站内消息通知 Service
- SSE 长连接管理（订阅/推送/断线重连）
- Spring Security + JWT 认证配置
- MySQL Schema：`user`、`works`、`notification`、`conversation`

**关联用户故事**：US-001~US-009

---

### U9：aigc-admin（管理后台服务）

| 属性 | 描述 |
|------|------|
| **类型** | 独立微服务（Spring MVC） |
| **优先级** | P3 |
| **开发顺序** | 第9个（与U8并行） |
| **预计复杂度** | 中等 |
| **端口** | 8086 |

**交付内容**：
- 模型管理控制台 Controller + Service
- 用户/租户管理 Controller + Service
- 计费财务管理 Controller + Service
- 任务监控与干预 Controller + Service
- 系统配置管理 Controller + Service
- 数据统计看板 Controller + Service
- 管理员认证（独立JWT，与C端隔离）
- MySQL Schema：`admin_user`、`admin_operation_log`、`system_config`

**关联用户故事**：US-011~US-014

---

### U10：aigc-scheduler（定时任务服务）

| 属性 | 描述 |
|------|------|
| **类型** | 独立微服务（Spring MVC + XXL-JOB） |
| **优先级** | P4 |
| **开发顺序** | 第10个（依赖U7、U5、U4） |
| **预计复杂度** | 中等 |
| **端口** | 8087 |

**交付内容**：
- XXL-JOB 执行器配置
- `BillingSettlementJob`（日结/月结/配额重置）
- `TaskMaintenanceJob`（超时扫描/僵尸清理/归档）
- `ModelHealthCheckJob`（健康检查/熔断探测）
- `ReportGenerationJob`（统计报表生成）
- 分布式锁（Redis）防止重复执行

**关联用户故事**：US-002（配额重置）、US-012（任务维护）

---

## 开发顺序与并行策略

```
阶段1（串行）:  U1(base) + U2(tools)  ← 必须最先完成
                    |
阶段2（并行）:  U3(gateway) | U4(model)  ← 可并行开发
                    |
阶段3（并行）:  U5(task) | U6(file) | U7(billing)  ← 可并行开发
                    |
阶段4（并行）:  U8(business) | U9(admin)  ← 可并行开发
                    |
阶段5（串行）:  U10(scheduler)  ← 依赖U7/U5/U4完成
```
