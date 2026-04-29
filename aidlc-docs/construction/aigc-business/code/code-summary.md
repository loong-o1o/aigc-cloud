# U8: aigc-business 代码生成摘要

**日期**: 2026-04-27 | **状态**: 完成

---

## 生成文件清单

### 项目结构
- `aigc-business/pom.xml` — 模块 POM（WebFlux、Security、MySQL、Redis、Nacos）

### 启动类 + 配置
- `AigcBusinessApplication.java`
- `config/SecurityConfig.java` — 关闭默认认证，认证由网关完成
- `config/UserContextFilter.java` — 从 Header 提取用户信息注入 Reactor Context

### 领域模型 + Mapper
- `domain/User.java` — 用户实体（含登录失败计数、锁定机制）
- `domain/Works.java` — 作品实体（含分享码、标签）
- `mapper/UserMapper.java` + `mapper/WorksMapper.java`

### DTO
- `dto/RegisterRequest.java` — 注册请求（含 Bean Validation）
- `dto/LoginRequest.java` — 登录请求
- `dto/LoginResponse.java` — 登录响应（含 JWT Token）

### 下游服务客户端
- `client/ModelClient.java` — 调用 aigc-model（文本流式/图像/视频/TTS）
- `client/TaskClient.java` — 调用 aigc-task（创建任务/SSE订阅/取消）
- `client/BillingClient.java` — 调用 aigc-billing（配额校验，异常时放行）

### 业务服务
- `service/UserService.java` — 注册/登录（BCrypt + JWT）/个人信息，含防暴力破解（5次失败锁30分钟）
- `service/WorksService.java` — 作品库 CRUD + 标签 + 分享链接（7天有效期）
- `service/TextCreationService.java` — 文本生成 + 多轮对话，SSE 流式，完成后异步保存作品
- `service/ImageCreationService.java` — 图像任务提交 + SSE 状态订阅（透传 aigc-task）
- `service/VideoCreationService.java` — 视频任务提交 + SSE + 取消
- `service/AudioCreationService.java` — TTS 任务提交

### Controller（6个）
- `UserController` — /api/v1/user/**
- `TextCreationController` — /api/v1/creation/text/**（generate + chat）
- `ImageCreationController` — /api/v1/creation/image/**
- `VideoCreationController` — /api/v1/creation/video/**（含取消）
- `AudioCreationController` — /api/v1/creation/audio/tts
- `WorksController` — /api/v1/works/**

### 数据库
- `resources/db/migration/V1__create_business_tables.sql` — user、works、conversation 三张表

### 配置文件
- `resources/application.yml` + `bootstrap.yml`

### 测试
- `UserServiceTest.java` — 用户服务测试（4个用例：空账号/注册成功/账号不存在/封禁用户）

---

## 关键设计决策

1. **认证下沉到网关**：SecurityConfig 关闭 Spring Security 默认认证，UserContextFilter 从 Header 提取用户信息，避免重复 JWT 解析
2. **防暴力破解**：登录失败 5 次锁定账号 30 分钟，失败次数存 MySQL，重启不丢失
3. **SSE 透传**：图像/视频任务的 SSE 状态流直接从 aigc-task 透传给客户端，aigc-business 不维护 Sink
4. **文本创作异步保存**：流式生成完成后 `.doOnComplete()` 异步保存作品，不阻塞 SSE 流
5. **计费服务降级**：BillingClient 异常时 `onErrorReturn(true)` 放行，避免计费服务故障影响创作功能
6. **阻塞操作隔离**：所有 MySQL 操作通过 `Schedulers.boundedElastic()` 切换到独立线程池，不阻塞 Netty 事件循环
