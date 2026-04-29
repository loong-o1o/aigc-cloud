# U4: aigc-model 代码生成计划

**单元**: aigc-model（模型管理服务）  
**日期**: 2026-04-27  
**关联故事**: US-003、US-004、US-005、US-007、US-008、US-011  
**依赖**: U1(aigc-base)、U2(aigc-common-tools)

---

## 代码位置
- **应用代码**: `aigc-platform/aigc-model/src/main/java/com/aigc/model/`
- **配置文件**: `aigc-platform/aigc-model/src/main/resources/`
- **测试代码**: `aigc-platform/aigc-model/src/test/java/com/aigc/model/`
- **文档**: `aidlc-docs/construction/aigc-model/code/`

---

## 执行步骤

- [x] Step 1: 创建 aigc-model 模块 POM
- [x] Step 2: 创建主启动类（AigcModelApplication.java）
- [x] Step 3: 创建统一请求/响应 DTO（UnifiedTextRequest、UnifiedImageRequest、UnifiedVideoRequest、UnifiedAudioRequest、UnifiedResponse、ThirdPartyTaskStatus）
- [x] Step 4: 创建 ModelGatewayService 接口及实现（ModelGatewayServiceImpl）
- [x] Step 5: 创建 ModelAdapter 接口
- [x] Step 6: 创建 VolcEngineAdapter（火山引擎适配器）
- [x] Step 7: 创建 AliyunAdapter（阿里云适配器）
- [x] Step 8: 创建 OpenAIAdapter（OpenAI 兼容适配器）
- [x] Step 9: 创建 PrivateModelAdapter（自托管模型适配器）
- [x] Step 10: 创建 ModelAdapterFactory（适配器工厂）
- [x] Step 11: 创建 ModelRouterService（路由服务，含熔断状态管理）
- [x] Step 12: 创建 ModelConfig 实体 + ModelConfigMapper + ModelConfigService
- [x] Step 13: 创建 ParamMapping 实体 + ParamMappingMapper + 参数映射引擎
- [x] Step 14: 创建 ModelCallLog（MongoDB 文档）+ ModelCallLogService
- [x] Step 15: 创建 ModelErrorTranslator（双语错误映射）
- [x] Step 16: 创建 WebClientConfig（连接池配置）
- [x] Step 17: 创建 ModelController（对外 REST API）
- [x] Step 18: 创建 application.yml + bootstrap.yml
- [x] Step 19: 创建 MySQL Schema（model_config、param_mapping）
- [x] Step 20: 创建单元测试（ModelAdapterFactoryTest、ModelRouterServiceTest、ModelErrorTranslatorTest）
- [x] Step 21: 生成代码摘要文档（code-summary.md）

---

## 单元上下文

### 依赖关系
- 依赖 `aigc-base`：Result、ErrorCode、ModelException、BaseTenantEntity、CacheKeyConstants
- 依赖 `aigc-common-tools`：CryptoUtils（API Key 解密）、JsonUtils、SnowflakeIdGenerator
- 依赖 MySQL：model_config、param_mapping 表
- 依赖 Redis：模型健康状态缓存、配置缓存
- 依赖 MongoDB：model_call_log、model_error_log Collection
- 依赖 Nacos：服务注册 + 配置中心

### 对外接口（供 aigc-business、aigc-task 调用）
- `POST /internal/model/text/stream` — 文本流式生成
- `POST /internal/model/text` — 文本非流式生成
- `POST /internal/model/image/submit` — 提交图像生成任务
- `POST /internal/model/video/submit` — 提交视频生成任务
- `POST /internal/model/audio/tts` — TTS 音频生成
- `GET  /internal/model/task/status` — 查询第三方任务状态
- `GET  /internal/model/config/list` — 获取可用模型列表
