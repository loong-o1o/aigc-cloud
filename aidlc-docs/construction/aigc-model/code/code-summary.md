# U4: aigc-model 代码生成摘要

**日期**: 2026-04-27 | **状态**: 完成

---

## 生成文件清单

### 项目结构
- `aigc-model/pom.xml` — 模块 POM（WebFlux、MySQL、Redis、MongoDB、Nacos）

### 启动类
- `AigcModelApplication.java` — 主启动类

### DTO（统一请求/响应）
- `dto/UnifiedTextRequest.java` — 统一文本请求（含多轮对话 messages）
- `dto/UnifiedImageRequest.java` — 统一图像请求
- `dto/UnifiedVideoRequest.java` — 统一视频请求
- `dto/UnifiedAudioRequest.java` — 统一音频（TTS）请求
- `dto/UnifiedResponse.java` — 统一响应（含 Token 用量）
- `dto/ThirdPartyTaskStatus.java` — 第三方任务状态

### 核心服务
- `service/ModelGatewayService.java` — 统一调用接口（接口定义）
- `service/impl/ModelGatewayServiceImpl.java` — 实现（路由→配置→适配→调用→重试→日志）
- `service/ModelRouterService.java` — 路由服务（加权随机 + Redis 熔断状态）
- `service/ModelConfigService.java` — 配置管理服务（MySQL + Redis 缓存）
- `service/ModelCallLogService.java` — 调用日志服务（异步写 MongoDB）

### 适配器层（适配器模式）
- `adapter/ModelAdapter.java` — 适配器接口
- `adapter/ModelAdapterFactory.java` — 适配器工厂（Spring 自动注入，无需手动注册）
- `adapter/impl/VolcEngineAdapter.java` — 火山引擎（文本/图像/视频/TTS）
- `adapter/impl/AliyunAdapter.java` — 阿里云（通义万相图像）
- `adapter/impl/OpenAIAdapter.java` — OpenAI 兼容接口（文本/图像/TTS）
- `adapter/impl/PrivateModelAdapter.java` — 自托管模型（Ollama/vLLM）

### 领域模型
- `domain/ModelConfig.java` — 模型配置实体（MyBatis-Plus）
- `domain/ModelInstance.java` — 模型实例（路由选择单元）
- `domain/ParamMapping.java` — 参数映射规则实体
- `document/ModelCallLog.java` — 调用日志（MongoDB 文档）

### 错误处理
- `error/ModelErrorTranslator.java` — 双语错误翻译（原始错误 + 中文友好提示 + 是否可重试）

### 配置
- `config/WebClientConfig.java` — WebClient 连接池（最大500连接，30s空闲超时）

### Controller
- `controller/ModelController.java` — 内部 REST API（/internal/model/**）

### 数据库
- `mapper/ModelConfigMapper.java` — MyBatis-Plus Mapper
- `resources/db/migration/V1__create_model_tables.sql` — MySQL 建表脚本（含示例数据）

### 配置文件
- `resources/application.yml` — 完整配置（MySQL/Redis/MongoDB/Nacos）
- `resources/bootstrap.yml` — Nacos 引导配置

### 测试
- `ModelAdapterFactoryTest.java` — 适配器工厂测试（6个用例）
- `ModelErrorTranslatorTest.java` — 错误翻译测试（5个用例）

---

## 关键设计决策

1. **适配器模式 + 工厂自动注册**：新增厂商只需实现 ModelAdapter 接口并加 @Component，工厂通过 Spring 自动收集，零配置
2. **Redis 熔断状态共享**：熔断状态存 Redis 而非内存，多实例部署时所有节点共享同一熔断状态
3. **加权随机路由**：同一 modelId 可配置多个实例（不同权重），实现流量分配和灰度发布
4. **Reactor retryWhen 指数退避**：仅重试 429/5xx 等可重试错误，400/401 等不重试，避免无效重试
5. **API Key AES-GCM 加密**：密钥不明文存储，运行时解密，防止数据库泄露导致 API Key 暴露
6. **异步日志记录**：MongoDB 写入使用 .subscribeOn(Schedulers.boundedElastic())，不阻塞主调用流程
7. **备用模型自动切换**：主模型熔断时自动切换到 fallback_model_id 配置的备用模型，对上层透明
