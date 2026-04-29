# U8: aigc-business 代码生成计划

**单元**: aigc-business（C端业务服务）  
**日期**: 2026-04-27  
**关联故事**: US-001~US-009  
**依赖**: U1~U7 全部

---

## 代码位置
- **应用代码**: `aigc-platform/aigc-business/src/main/java/com/aigc/business/`
- **配置文件**: `aigc-platform/aigc-business/src/main/resources/`
- **测试代码**: `aigc-platform/aigc-business/src/test/java/com/aigc/business/`
- **文档**: `aidlc-docs/construction/aigc-business/code/`

---

## 执行步骤

- [x] Step 1: 创建 aigc-business 模块 POM
- [x] Step 2: 创建主启动类 + Spring Security 配置
- [x] Step 3: 创建用户实体（User）+ Mapper + UserService（注册/登录/个人信息）
- [x] Step 4: 创建 Works 实体 + Mapper + WorksService（作品库管理）
- [x] Step 5: 创建下游服务客户端（ModelClient、TaskClient、BillingClient、FileClient）
- [x] Step 6: 创建 TextCreationService（文本生成 + 多轮对话，SSE 流式）
- [x] Step 7: 创建 ImageCreationService（图像任务提交 + SSE 订阅）
- [x] Step 8: 创建 VideoCreationService（视频任务提交 + SSE 订阅 + 取消）
- [x] Step 9: 创建 AudioCreationService（TTS 任务提交）
- [x] Step 10: 创建 UserController + TextCreationController + ImageCreationController
- [x] Step 11: 创建 VideoCreationController + AudioCreationController + WorksController
- [x] Step 12: 创建 application.yml + bootstrap.yml
- [x] Step 13: 创建 MySQL Schema（user、works、conversation）
- [x] Step 14: 创建单元测试（UserServiceTest、TextCreationServiceTest）
- [x] Step 15: 生成代码摘要文档（code-summary.md）
