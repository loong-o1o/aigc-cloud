# U1: aigc-base - 功能设计

**单元**: aigc-base（基础模块）  
**类型**: Maven公共模块，非独立服务  
**日期**: 2026-04-24

---

## 核心职责

aigc-base 是所有微服务的基础依赖，提供：
1. 统一响应规范（Result + 错误码）
2. 公共实体基类（BaseEntity、BaseTenantEntity）
3. 多租户上下文传递（TenantContext）
4. 用户安全上下文（UserContext）
5. 全局异常处理
6. 公共配置（MyBatis-Plus、Redis、Jackson）
7. 领域事件基础设施
8. 公共常量与枚举

---

## 业务逻辑模型

### 1. 统一响应体设计

```
Result<T>
  ├── code: int          (业务状态码，0=成功)
  ├── message: String    (提示信息)
  ├── data: T            (响应数据，泛型)
  ├── traceId: String    (链路追踪ID，从请求Header注入)
  └── timestamp: long    (响应时间戳，毫秒)

工厂方法：
  Result.success(data)           → code=0, message="success"
  Result.success()               → code=0, data=null
  Result.fail(ErrorCode)         → code=errorCode.code, message=errorCode.message
  Result.fail(code, message)     → 自定义错误
```

### 2. 错误码体系

```
ErrorCode 枚举（分段设计）：
  通用错误 (1000-1999):
    SUCCESS(0, "成功")
    PARAM_ERROR(1001, "参数错误")
    UNAUTHORIZED(1002, "未认证，请先登录")
    FORBIDDEN(1003, "无权限访问")
    NOT_FOUND(1004, "资源不存在")
    SYSTEM_ERROR(1999, "系统内部错误")

  用户/业务 (2000-2999):
    USER_NOT_FOUND(2001, "用户不存在")
    QUOTA_EXCEEDED(2002, "配额已用尽")
    USER_BANNED(2003, "账号已被封禁")

  模型服务 (3000-3999):
    MODEL_UNAVAILABLE(3001, "模型服务暂不可用")
    MODEL_PARAM_ERROR(3002, "模型参数错误")
    MODEL_TIMEOUT(3003, "模型调用超时，请重试")
    MODEL_CONTENT_VIOLATION(3004, "内容不符合规范，请修改后重试")

  任务服务 (4000-4999):
    TASK_NOT_FOUND(4001, "任务不存在")
    TASK_CANCELLED(4002, "任务已取消")
    TASK_TIMEOUT(4003, "任务处理超时")
    TASK_FAILED(4004, "任务处理失败")

  计费服务 (5000-5999):
    QUOTA_LIMIT(5001, "配额超限，请升级套餐")
    BILL_ERROR(5002, "账单生成失败")

  文件服务 (6000-6999):
    FILE_UPLOAD_FAILED(6001, "文件上传失败")
    FILE_NOT_FOUND(6002, "文件不存在")
```

### 3. 实体基类设计

```
BaseEntity（所有实体基类）：
  id: Long                  (雪花算法ID，@TableId)
  createTime: LocalDateTime (创建时间，自动填充)
  updateTime: LocalDateTime (更新时间，自动填充)
  createBy: Long            (创建人ID，从UserContext获取)
  updateBy: Long            (更新人ID，从UserContext获取)
  deleted: Integer          (逻辑删除：0=正常，1=已删除，@TableLogic)

BaseTenantEntity extends BaseEntity：
  tenantId: Long            (租户ID，从TenantContext获取，@TableField)
  → MyBatis-Plus多租户插件自动注入查询条件
```

### 4. 上下文传递设计

```
TenantContext（多租户上下文）：
  存储：ThreadLocal<Long>
  生命周期：请求开始注入（从JWT解析），请求结束清理
  操作：set(tenantId) / get() / clear()
  
UserContext（用户安全上下文）：
  存储：ThreadLocal<UserInfo>
  UserInfo字段：userId, tenantId, username, roles, permissions
  生命周期：同TenantContext
  操作：set(userInfo) / get() / getUserId() / getTenantId() / clear()

注意：WebFlux响应式环境使用 Reactor Context 替代 ThreadLocal
  → ReactiveUserContext：基于 Mono.contextWrite / Mono.deferContextual
```

### 5. 异常处理设计

```
异常层次：
  BizException（业务异常基类）
    ├── ModelException（模型服务异常）
    ├── TaskException（任务服务异常）
    ├── BillingException（计费服务异常）
    └── FileException（文件服务异常）

全局异常处理器（WebFlux版）：
  GlobalExceptionHandler implements WebExceptionHandler
    BizException → Result.fail(e.getCode(), e.getMessage())
    MethodArgumentNotValidException → Result.fail(PARAM_ERROR, 字段校验信息)
    WebClientResponseException → 根据状态码映射模型错误
    TimeoutException → Result.fail(MODEL_TIMEOUT)
    Throwable → Result.fail(SYSTEM_ERROR)

全局异常处理器（MVC版）：
  GlobalMvcExceptionHandler @RestControllerAdvice
    同上，适用于 admin/scheduler/billing/file 服务
```

### 6. 领域事件设计

```
DomainEvent（领域事件基类）：
  eventId: String       (UUID，幂等键)
  eventType: String     (事件类型，如 "billing.usage.recorded")
  occurredAt: Instant   (事件发生时间)
  payload: Object       (事件数据)

EventPublisher（事件发布工具）：
  publishLocal(event)   → Spring ApplicationEvent（同进程）
  publishRemote(event, exchange, routingKey) → RabbitMQ（跨服务）

MQ消息基类 MqMessage：
  messageId: String     (幂等键，消费端去重)
  messageType: String
  timestamp: Instant
  payload: Object
```
