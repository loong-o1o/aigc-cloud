# U1: aigc-base 代码生成摘要

**日期**: 2026-04-24 | **状态**: 完成

---

## 生成文件清单

### 项目结构
- `aigc-platform/pom.xml` — 父POM，管理所有模块和依赖版本
- `aigc-platform/aigc-base/pom.xml` — aigc-base 模块POM

### 统一响应
- `result/Result.java` — 统一响应体（泛型，含traceId）
- `result/PageResult.java` — 分页响应结果

### 枚举
- `enums/ErrorCode.java` — 错误码枚举（7个分段，30+错误码）
- `enums/TaskStatus.java` — 任务状态枚举（含终态/活跃态判断）
- `enums/ModelType.java` — 模型类型枚举（含异步/流式判断）
- `enums/BillingMode.java` — 计费模式枚举

### 异常
- `exception/BizException.java` — 业务异常基类
- `exception/ModelException.java` — 模型异常（含rawError、apiTaskId）
- `exception/TaskException.java` — 任务异常
- `exception/BillingException.java` — 计费异常
- `exception/FileException.java` — 文件异常

### 实体基类
- `entity/BaseEntity.java` — 公共实体基类（雪花ID、时间、逻辑删除）
- `entity/BaseTenantEntity.java` — 多租户实体基类
- `query/BasePageQuery.java` — 统一分页查询参数

### 上下文
- `context/TenantContext.java` — 多租户上下文（ThreadLocal）
- `context/UserContext.java` — 用户安全上下文（ThreadLocal）
- `context/ReactiveUserContext.java` — 响应式用户上下文（Reactor Context）

### 常量
- `constants/CacheKeyConstants.java` — Redis缓存Key常量（含工具方法）
- `constants/MqConstants.java` — RabbitMQ Exchange/Queue/RoutingKey常量

### 配置
- `config/MybatisPlusConfig.java` — MyBatis-Plus配置（多租户、分页、乐观锁、自动填充）
- `config/JacksonConfig.java` — Jackson全局配置（时间格式、空值处理）

### 异常处理器
- `handler/GlobalReactiveExceptionHandler.java` — WebFlux全局异常处理器
- `handler/GlobalMvcExceptionHandler.java` — Spring MVC全局异常处理器

### 领域事件
- `event/DomainEvent.java` — 领域事件基类（含eventId、eventType）
- `event/MqMessage.java` — MQ消息基类（含messageId幂等键）

### 测试
- `ResultTest.java` — Result响应体测试（5个用例）
- `UserContextTest.java` — 用户上下文测试（3个用例）
- `TaskStatusTest.java` — 任务状态枚举测试（2个用例）

---

## 关键设计决策

1. **双模式异常处理器**：通过 `@ConditionalOnWebApplication` 自动选择 WebFlux 或 MVC 版本
2. **响应式上下文**：`ReactiveUserContext` 基于 Reactor Context，避免 WebFlux 中 ThreadLocal 失效问题
3. **错误码分段**：按业务模块分段（1000-6999），便于快速定位问题所属服务
4. **ModelException 双语错误**：同时保存 rawError（运维用）和 friendlyMessage（用户用）
5. **多租户插件**：通过 `IGNORE_TENANT_TABLES` 白名单跳过系统级表的租户过滤
