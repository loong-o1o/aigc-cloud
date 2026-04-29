# U3: aigc-gateway 代码生成计划

**单元**: aigc-gateway（API网关）  
**日期**: 2026-04-27  
**关联故事**: US-001（认证）、所有需要API访问的故事  
**依赖**: U1(aigc-base)、U2(aigc-common-tools)

---

## 代码位置
- **应用代码**: `aigc-platform/aigc-gateway/src/main/java/com/aigc/gateway/`
- **配置文件**: `aigc-platform/aigc-gateway/src/main/resources/`
- **测试代码**: `aigc-platform/aigc-gateway/src/test/java/com/aigc/gateway/`
- **文档**: `aidlc-docs/construction/aigc-gateway/code/`

---

## 执行步骤

- [x] Step 1: 创建 aigc-gateway 模块 POM（pom.xml）
- [x] Step 2: 创建主启动类（AigcGatewayApplication.java）
- [x] Step 3: 创建配置属性类（GatewayProperties.java）
- [x] Step 4: 创建 BlacklistFilter（IP黑名单过滤器）
- [x] Step 5: 创建 TraceIdFilter（TraceId注入过滤器）
- [x] Step 6: 创建 RateLimitFilter（Redis限流过滤器，含Lua脚本）
- [x] Step 7: 创建 GatewayAuthFilter（JWT认证全局过滤器）
- [x] Step 8: 创建 CorsConfig（全局跨域配置）
- [x] Step 9: 创建 GatewayExceptionHandler（网关层统一异常处理）
- [x] Step 10: 创建 application.yml（路由规则、Nacos、Redis配置）
- [x] Step 11: 创建 bootstrap.yml（Nacos Config 配置中心引导配置）
- [x] Step 12: 创建单元测试（GatewayAuthFilterTest、RateLimitFilterTest）
- [x] Step 13: 生成代码摘要文档（code-summary.md）

---

## 单元上下文

### 依赖关系
- 依赖 `aigc-base`：使用 `Result<T>`、`ErrorCode`、`JwtUtils`（通过 aigc-common-tools）
- 依赖 `aigc-common-tools`：使用 `JwtUtils` 解析 JWT Token
- 依赖 Nacos：服务发现（路由目标）+ 配置中心（动态参数）
- 依赖 Redis：限流计数 + IP 黑名单存储

### 对外接口
- 监听端口 8080，作为所有客户端请求的统一入口
- 向下游服务注入 Header：`X-User-Id`、`X-Tenant-Id`、`X-Username`、`X-Trace-Id`

### 路由规则
| 路由ID | 路径前缀 | 下游服务 |
|--------|---------|---------|
| aigc-business-route | /api/v1/user/**, /api/v1/creation/**, /api/v1/works/** | lb://aigc-business |
| aigc-model-route | /api/v1/model/** | lb://aigc-model |
| aigc-task-route | /api/v1/task/** | lb://aigc-task |
| aigc-billing-route | /api/v1/billing/**, /api/v1/quota/** | lb://aigc-billing |
| aigc-file-route | /api/v1/file/** | lb://aigc-file |
| aigc-admin-route | /admin/** | lb://aigc-admin |
