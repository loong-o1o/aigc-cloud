# U3: aigc-gateway - 功能设计

**单元**: aigc-gateway（API网关）  
**类型**: 独立微服务，Spring Cloud Gateway（底层 Netty）  
**端口**: 8080  
**日期**: 2026-04-27

---

## 核心职责

aigc-gateway 是整个平台的统一流量入口，所有客户端请求必须经过网关：

1. **路由转发**：将请求路由到对应下游微服务
2. **JWT认证**：解析并校验 Authorization Header，注入用户身份信息
3. **全局限流**：基于 Redis 实现 QPS 限流，防止流量冲击
4. **跨域处理**：统一 CORS 配置
5. **黑名单拦截**：IP 黑名单过滤
6. **TraceId 注入**：为每个请求生成链路追踪 ID

---

## 业务逻辑模型

### 1. 请求处理流水线

```
客户端请求
    |
    v
[BlacklistFilter]       优先级: -200
    | IP 在黑名单? → 403 Forbidden
    |
    v
[TraceIdFilter]         优先级: -100
    | 生成/传递 TraceId，注入 X-Trace-Id Header
    |
    v
[RateLimitFilter]       优先级: -50
    | 超过 QPS 限制? → 429 Too Many Requests
    |
    v
[GatewayAuthFilter]     优先级: 0
    | 白名单路径? → 直接放行
    | 无 Token? → 401 Unauthorized
    | Token 无效/过期? → 401 Unauthorized
    | Token 有效 → 注入 X-User-Id, X-Tenant-Id, X-Username Header
    |
    v
[路由转发]
    | 根据路由规则转发至下游服务
    |
    v
下游微服务响应
```

### 2. JWT 认证逻辑

```
GatewayAuthFilter.filter(exchange, chain)
    |
    +-- 1. 检查请求路径是否在白名单
    |       白名单: /api/v1/user/login, /api/v1/user/register, /actuator/**
    |       命中白名单 → chain.filter(exchange) 直接放行
    |
    +-- 2. 提取 Authorization Header
    |       不存在或不以 "Bearer " 开头 → 返回 401
    |
    +-- 3. 调用 JwtUtils.parseToken(token, secret)
    |       解析失败（签名错误/格式错误）→ 返回 401
    |       Token 已过期 → 返回 401（错误码 1002）
    |
    +-- 4. 提取 Claims: userId, tenantId, username
    |
    +-- 5. 构建新的 ServerHttpRequest，注入 Header:
    |       X-User-Id: {userId}
    |       X-Tenant-Id: {tenantId}
    |       X-Username: {username}
    |
    +-- 6. chain.filter(exchange.mutate().request(newRequest).build())
```

### 3. 限流逻辑

```
RateLimitFilter.filter(exchange, chain)
    |
    +-- 1. 获取限流 Key
    |       已认证用户: "rate_limit:user:{userId}"
    |       未认证请求: "rate_limit:ip:{clientIp}"
    |
    +-- 2. Redis INCR + EXPIRE 滑动窗口计数
    |       Lua 脚本（原子操作）:
    |         current = INCR key
    |         if current == 1: EXPIRE key 1  (1秒窗口)
    |         if current > limit: return 0 (超限)
    |         return 1 (允许)
    |
    +-- 3. 超限 → 返回 429，Body: Result.fail(RATE_LIMIT_EXCEEDED)
    +-- 4. 未超限 → chain.filter(exchange)

限流配置（可通过 Nacos 动态调整）:
    全局默认: 100 QPS/IP
    已认证用户: 200 QPS/用户
    特定路径（如 /api/v1/creation/**）: 50 QPS/用户
```

### 4. 路由规则设计

```
路由规则（application.yml 配置）:

aigc-business 路由:
    id: aigc-business-route
    uri: lb://aigc-business
    predicates:
        - Path=/api/v1/user/**, /api/v1/creation/**, /api/v1/works/**
    filters:
        - StripPrefix=0

aigc-model 路由:
    id: aigc-model-route
    uri: lb://aigc-model
    predicates:
        - Path=/api/v1/model/**
    filters:
        - StripPrefix=0

aigc-task 路由:
    id: aigc-task-route
    uri: lb://aigc-task
    predicates:
        - Path=/api/v1/task/**
    filters:
        - StripPrefix=0

aigc-billing 路由:
    id: aigc-billing-route
    uri: lb://aigc-billing
    predicates:
        - Path=/api/v1/billing/**, /api/v1/quota/**
    filters:
        - StripPrefix=0

aigc-file 路由:
    id: aigc-file-route
    uri: lb://aigc-file
    predicates:
        - Path=/api/v1/file/**
    filters:
        - StripPrefix=0

aigc-admin 路由（独立认证，不经过 GatewayAuthFilter）:
    id: aigc-admin-route
    uri: lb://aigc-admin
    predicates:
        - Path=/admin/**
    filters:
        - StripPrefix=0
```

### 5. 黑名单 IP 过滤逻辑

```
BlacklistFilter.filter(exchange, chain)
    |
    +-- 1. 获取客户端 IP（优先 X-Forwarded-For，其次 RemoteAddress）
    |
    +-- 2. 查询 Redis Set: SISMEMBER "blacklist:ip" {clientIp}
    |       命中 → 返回 403 Forbidden
    |       未命中 → chain.filter(exchange)

黑名单管理:
    由 aigc-admin 服务通过 Redis 命令维护
    SADD blacklist:ip {ip}   → 加入黑名单
    SREM blacklist:ip {ip}   → 移出黑名单
```

### 6. TraceId 注入逻辑

```
TraceIdFilter.filter(exchange, chain)
    |
    +-- 1. 检查请求是否已携带 X-Trace-Id Header
    |       已携带 → 使用现有 TraceId（上游传递）
    |       未携带 → 生成新 TraceId: UUID.randomUUID().toString().replace("-", "")
    |
    +-- 2. 注入 X-Trace-Id 到下游请求 Header
    +-- 3. 注入 X-Trace-Id 到响应 Header（方便客户端排查问题）
    +-- 4. chain.filter(exchange)
```

### 7. CORS 配置

```
全局 CORS 配置:
    allowedOriginPatterns: ["*"]   (生产环境应限制为具体域名)
    allowedMethods: [GET, POST, PUT, DELETE, OPTIONS, PATCH]
    allowedHeaders: ["*"]
    allowCredentials: true
    maxAge: 3600 (秒)
```

---

## 错误响应规范

所有网关层错误统一返回 `Result<Void>` 格式：

| 场景 | HTTP状态码 | 业务错误码 | 消息 |
|------|-----------|-----------|------|
| IP 黑名单 | 403 | 1003 | 无权限访问 |
| 未携带 Token | 401 | 1002 | 未认证，请先登录 |
| Token 无效/过期 | 401 | 1002 | 未认证，请先登录 |
| 限流触发 | 429 | 1005 | 请求过于频繁，请稍后重试 |
| 下游服务不可用 | 503 | 1999 | 系统内部错误 |

---

## 配置管理

```yaml
# 静态配置（application.yml）
server:
  port: 8080

spring:
  application:
    name: aigc-gateway
  cloud:
    nacos:
      discovery:
        server-addr: ${NACOS_ADDR:localhost:8848}
        namespace: ${NACOS_NAMESPACE:dev}
      config:
        server-addr: ${NACOS_ADDR:localhost:8848}
        namespace: ${NACOS_NAMESPACE:dev}
        file-extension: yaml

# 动态配置（Nacos，热加载）
gateway:
  jwt:
    secret: ${JWT_SECRET}
    white-list:
      - /api/v1/user/login
      - /api/v1/user/register
      - /actuator/**
      - /admin/api/v1/auth/login
  rate-limit:
    default-qps: 100
    user-qps: 200
    creation-qps: 50
  blacklist:
    redis-key: blacklist:ip
```

---

## 关键设计决策

1. **过滤器优先级顺序**：黑名单(-200) → TraceId(-100) → 限流(-50) → 认证(0)，确保非法请求尽早拦截
2. **限流 Lua 脚本**：使用 Redis Lua 脚本保证 INCR + EXPIRE 的原子性，防止竞态条件
3. **JWT 无状态验证**：网关只做 Token 签名验证，不查数据库，保证高性能
4. **Header 传递用户身份**：下游服务通过 X-User-Id / X-Tenant-Id Header 获取用户信息，无需重复解析 JWT
5. **Admin 路由独立**：/admin/** 路径不经过 C 端 JWT 过滤器，由 aigc-admin 服务自行处理管理员认证
6. **动态配置热加载**：限流参数、JWT 白名单通过 Nacos Config 动态调整，无需重启
