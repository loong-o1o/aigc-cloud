# U4: aigc-model - 功能设计

**单元**: aigc-model（模型管理服务）  
**类型**: 独立微服务，Spring Boot 3.x + Spring WebFlux（Netty）  
**端口**: 8082  
**日期**: 2026-04-27  
**关联故事**: US-003、US-004、US-005、US-007、US-008、US-011

---

## 核心职责

aigc-model 是平台的模型能力中台，屏蔽各 AI 厂商的差异：

1. **统一调用接口**：对上层服务暴露统一的模型调用 API，屏蔽厂商差异
2. **参数映射**：统一参数 ↔ 厂商特定参数的双向转换
3. **模型路由**：权重轮询 + 健康优先的智能路由
4. **熔断降级**：Sentinel 熔断 + 备用模型自动切换
5. **自动重试**：Reactor retryWhen + 指数退避
6. **调用日志**：MongoDB 记录完整调用链路（含原始错误 + 中文优化）
7. **配置管理**：模型配置 CRUD + Nacos 热发布

---

## 业务逻辑模型

### 1. 统一调用流水线

```
上层服务调用 ModelGatewayService.generateTextStream(request)
    |
    v
[ModelRouterService.selectInstance]
    | 查询 Redis 中各实例健康状态
    | 过滤熔断中的实例
    | 按权重随机选择可用实例
    | 无可用实例 → 抛出 ModelException(MODEL_UNAVAILABLE)
    |
    v
[ModelConfigService.getModelConfig]
    | 从 Redis 缓存获取模型配置（缓存未命中则查 MySQL）
    |
    v
[ModelAdapterFactory.getAdapter(provider)]
    | 根据 provider 获取对应适配器实现
    |
    v
[adapter.convertRequest(unifiedRequest, config)]
    | 统一参数 → 厂商特定参数
    | 参数映射规则从 MySQL param_mapping 表读取
    |
    v
[WebClient 调用第三方 API]
    | .retryWhen(指数退避，最多3次，仅重试可重试错误)
    | .timeout(30s)
    | 调用成功 → adapter.convertResponse(vendorResponse)
    | 调用失败 → Sentinel 熔断评估 → 切换备用模型
    |
    v
[ModelCallLogService.recordCallLog（异步）]
    | 写入 MongoDB，不阻塞主流程
    |
    v
返回 Flux<String> / Mono<UnifiedResponse>
```

### 2. 模型路由逻辑

```
ModelRouterService.selectInstance(modelId, type)
    |
    +-- 1. 查询 MySQL model_config 表获取该 modelId 的所有实例
    |
    +-- 2. 批量查询 Redis 实例健康状态
    |       Key: "model:health:{instanceId}"
    |       Value: HEALTHY / DEGRADED / CIRCUIT_OPEN
    |
    +-- 3. 过滤掉 CIRCUIT_OPEN 状态的实例
    |
    +-- 4. 若无可用实例 → 抛出 ModelException(MODEL_UNAVAILABLE)
    |
    +-- 5. 按权重随机选择（加权随机算法）
    |       实例权重在 model_config 表中配置（weight 字段）
    |       权重越高，被选中概率越大
    |
    +-- 6. 返回选中的 ModelInstance

健康状态更新时机：
    - 调用成功 → 更新为 HEALTHY，重置失败计数
    - 调用失败（可重试错误）→ 失败计数 +1
    - 失败计数达阈值（默认5次/分钟）→ 更新为 CIRCUIT_OPEN，设置熔断时间（默认60s）
    - 熔断时间到期 → 更新为 DEGRADED（半开状态，允许少量探测请求）
    - 探测成功 → 恢复为 HEALTHY
```

### 3. 参数映射规则引擎

```
统一参数（UnifiedTextRequest）:
    modelId: String          (平台内部模型ID)
    prompt: String           (用户输入)
    systemPrompt: String     (系统提示词)
    temperature: Double      (0.0-2.0)
    maxTokens: Integer       (最大输出Token数)
    topP: Double             (0.0-1.0)
    stream: Boolean          (是否流式)
    messages: List<Message>  (多轮对话历史)

厂商参数映射示例（param_mapping 表中的 JSON 配置）:

火山引擎（doubao）:
    temperature → temperature (直接映射)
    maxTokens → max_tokens (字段名转换)
    topP → top_p (字段名转换)
    messages → messages (直接映射)
    stream → stream (直接映射)

OpenAI 兼容接口:
    与统一参数基本一致，直接映射

阿里云通义:
    temperature → parameters.temperature (嵌套路径)
    maxTokens → parameters.max_tokens (嵌套路径)
    messages → input.messages (嵌套路径)
```

### 4. 厂商适配器设计

```
ModelAdapter 接口:
    convertRequest(UnifiedRequest, ModelConfig) → Object (厂商请求体)
    convertResponse(Object vendorResponse) → UnifiedResponse
    convertStreamChunk(String chunk) → String (流式响应逐块转换)
    supportedTypes() → Set<ModelType>
    getProvider() → String

实现类:
    VolcEngineAdapter（火山引擎）:
        - 豆包文本生成（doubao-pro-32k、doubao-lite-32k）
        - 豆包图像生成（doubao-seedream-3-0）
        - 豆包视频生成（doubao-seedance-1-0）
        - 豆包 TTS（doubao-tts）
        - API: https://ark.volcengine.com/api/v3/

    AliyunAdapter（阿里云）:
        - 通义万相图像生成（wanx2.1-t2i-turbo）
        - API: https://dashscope.aliyuncs.com/api/v1/

    OpenAIAdapter（OpenAI 兼容接口）:
        - 支持所有 OpenAI 兼容的文本模型
        - API: 可配置（支持代理地址）

    PrivateModelAdapter（自托管模型）:
        - 支持 Ollama、vLLM 等本地部署模型
        - API: 从 model_config 表读取自定义地址
```

### 5. 错误处理与双语映射

```
ModelErrorTranslator.translate(provider, rawError, statusCode)
    |
    +-- 查询内置错误映射表（Map<String, String>）
    |
    +-- 映射规则示例:
    |   "rate_limit_exceeded" → "当前请求量过大，请稍后重试"
    |   "content_policy_violation" → "内容不符合平台规范，请修改后重试"
    |   "context_length_exceeded" → "输入内容过长，请缩短后重试"
    |   "model_not_found" → "所选模型暂不可用，请选择其他模型"
    |   "insufficient_quota" → "模型服务配额不足，请联系管理员"
    |   HTTP 429 → "请求过于频繁，请稍后重试"
    |   HTTP 503 → "模型服务暂时不可用，请稍后重试"
    |   未知错误 → "模型调用失败，请稍后重试"
    |
    +-- 返回 ModelErrorInfo { rawError, friendlyMessage, isRetryable }

错误记录（MongoDB model_error_log）:
    taskId: String
    provider: String
    modelId: String
    rawError: String        (原始错误，运维可见)
    friendlyMessage: String (中文友好提示，用户可见)
    statusCode: Integer
    isRetryable: Boolean
    occurredAt: Instant
```

### 6. 调用日志设计（MongoDB）

```
model_call_log Collection:
    _id: ObjectId
    traceId: String          (链路追踪ID，从请求Header获取)
    taskId: String           (关联任务ID，可为空)
    userId: Long
    tenantId: Long
    modelId: String
    provider: String
    modelType: String        (TEXT/IMAGE/AUDIO/VIDEO)
    requestParams: Object    (统一请求参数，脱敏后存储)
    responseStatus: String   (SUCCESS/FAILED/TIMEOUT)
    inputTokens: Integer     (输入Token数，文本模型)
    outputTokens: Integer    (输出Token数，文本模型)
    latencyMs: Long          (调用耗时，毫秒)
    thirdPartyTaskId: String (第三方任务ID，异步任务)
    errorInfo: Object        (错误信息，失败时记录)
    createdAt: Instant
```

### 7. 模型配置管理

```
ModelConfigService.saveModelConfig(config)
    |
    +-- 1. 校验配置参数（必填字段、参数范围）
    +-- 2. 写入 MySQL model_config 表
    +-- 3. 更新 Redis 缓存（Key: "model:config:{modelId}"）
    +-- 4. 发布 Nacos 配置（可选，用于其他服务感知模型变更）
    +-- 5. 返回保存结果

ModelConfigService.publishConfig(modelId)
    |
    +-- 1. 读取 MySQL 中的最新配置
    +-- 2. 推送至 Nacos Config（Data ID: aigc-model-config）
    +-- 3. 触发 aigc-model 服务的配置刷新（@RefreshScope）
    +-- 4. 更新 Redis 缓存
```

---

## 数据库设计

### MySQL 表

**model_config（模型配置表）**:
```sql
id              BIGINT PK
model_id        VARCHAR(64) UNIQUE  -- 平台内部模型ID（如 doubao-pro-32k）
model_name      VARCHAR(128)        -- 显示名称
provider        VARCHAR(32)         -- 厂商（volcengine/aliyun/openai/private）
model_type      VARCHAR(16)         -- TEXT/IMAGE/AUDIO/VIDEO
api_endpoint    VARCHAR(256)        -- API地址
api_key         VARCHAR(512)        -- 加密存储（AES-GCM）
model_version   VARCHAR(64)         -- 厂商模型版本号
weight          INT DEFAULT 100     -- 路由权重
is_enabled      TINYINT(1)          -- 是否启用
fallback_model_id VARCHAR(64)       -- 备用模型ID
max_retries     INT DEFAULT 3       -- 最大重试次数
timeout_seconds INT DEFAULT 30      -- 超时时间
created_at      DATETIME
updated_at      DATETIME
deleted         TINYINT(1) DEFAULT 0
tenant_id       BIGINT              -- 租户隔离
```

**param_mapping（参数映射表）**:
```sql
id              BIGINT PK
model_id        VARCHAR(64)         -- 关联 model_config.model_id
unified_param   VARCHAR(64)         -- 统一参数名（如 maxTokens）
vendor_param    VARCHAR(128)        -- 厂商参数路径（如 parameters.max_tokens）
transform_rule  TEXT                -- 转换规则（JSON，支持值映射）
created_at      DATETIME
updated_at      DATETIME
```

---

## 关键设计决策

1. **适配器模式**：每个厂商一个 Adapter，通过 Factory 统一管理，新增厂商只需实现接口
2. **API Key 加密存储**：使用 AES-GCM 加密存储在 MySQL，运行时解密，防止数据库泄露
3. **WebClient 连接池**：每个厂商独立的 ConnectionProvider，避免连接池竞争
4. **异步日志记录**：调用日志写入 MongoDB 使用 `.subscribeOn(Schedulers.boundedElastic())` 异步执行，不阻塞主流程
5. **熔断状态存 Redis**：熔断状态存储在 Redis 而非内存，支持多实例部署时状态共享
6. **参数映射 JSON 驱动**：映射规则存储在数据库，支持运行时动态调整，无需重新部署
