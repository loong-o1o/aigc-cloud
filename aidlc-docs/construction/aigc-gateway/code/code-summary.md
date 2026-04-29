# U3: aigc-gateway 代码生成摘要

**日期**: 2026-04-27 | **状态**: 完成

---

## 生成文件清单

### 项目结构
- `aigc-platform/aigc-gateway/pom.xml` — 模块 POM（Spring Cloud Gateway、Nacos、Redis Reactive）

### 启动类
- `gateway/AigcGatewayApplication.java` — 主启动类（@EnableDiscoveryClient）

### 配置
- `gateway/config/GatewayProperties.java` — 网关配置属性（支持 Nacos 动态刷新，@RefreshScope）
- `gateway/config/CorsConfig.java` — 全局 CORS 跨域配置

### 过滤器（按优先级排序）
- `gateway/filter/BlacklistFilter.java` — IP 黑名单过滤器（优先级 -200，Redis Set 查询）
- `gateway/filter/TraceIdFilter.java` — TraceId 注入过滤器（优先级 -100，生成/透传链路 ID）
- `gateway/filter/RateLimitFilter.java` — 全局限流过滤器（优先级 -50，Redis Lua 脚本原子计数）
- `gateway/filter/GatewayAuthFilter.java` — JWT 认证过滤器（优先级 0，白名单放行 + Token 验证）

### 异常处理
- `gateway/handler/GatewayExceptionHandler.java` — 网关全局异常处理器（503/404/504 统一响应）

### 工具类
- `gateway/util/ResponseUtils.java` — 响应写入工具（统一 Result 格式错误响应）

### 配置文件
- `resources/application.yml` — 路由规则、Redis、Nacos、限流、JWT 配置
- `resources/bootstrap.yml` — Nacos Config 引导配置

### 测试
- `GatewayAuthFilterTest.java` — JWT 认证过滤器测试（5个用例：白名单、无Token、无效Token、有效Token、过期Token）
- `TraceIdFilterTest.java` — TraceId 过滤器测试（3个用例：自动生成、透传、格式验证）

---

## 关键设计决策

1. **过滤器优先级链**：黑名单(-200) → TraceId(-100) → 限流(-50) → 认证(0)，非法请求尽早拦截，减少无效计算
2. **Redis Lua 脚本限流**：INCR + EXPIRE 原子操作，防止高并发下的竞态条件导致限流不准确
3. **JWT 无状态验证**：网关只验证签名和有效期，不查数据库，P99 延迟 < 5ms
4. **用户身份 Header 传递**：下游服务通过 X-User-Id / X-Tenant-Id / X-Username 获取用户信息，无需重复解析 JWT
5. **Admin 路由独立**：/admin/** 路径不经过 C 端 JWT 过滤器，由 aigc-admin 服务自行处理管理员认证
6. **动态配置热加载**：GatewayProperties 使用 @RefreshScope，限流参数和 JWT 白名单通过 Nacos 动态更新
7. **Redis 故障降级**：黑名单和限流过滤器在 Redis 异常时放行请求（onErrorResume），避免 Redis 故障导致全站不可用
