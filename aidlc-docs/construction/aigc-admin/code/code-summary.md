# U9: aigc-admin 代码生成摘要

**日期**: 2026-04-27 | **状态**: 完成

---

## 生成文件清单

- `aigc-admin/pom.xml` — 模块 POM（Spring MVC、Security、AOP、MySQL、Redis）
- `AigcAdminApplication.java`
- `config/AdminSecurityConfig.java` — 独立 JWT 认证，/admin/** 需认证
- `config/RestTemplateConfig.java` — @LoadBalanced RestTemplate（Nacos 负载均衡）
- `security/AdminJwtFilter.java` — 管理员 JWT 过滤器（独立 secret）
- `domain/AdminUser.java` + `mapper/AdminUserMapper.java`
- `domain/AdminOperationLog.java` + `mapper/AdminOperationLogMapper.java`
- `service/AdminAuthService.java` — 管理员登录（独立 JWT secret，8小时有效期）
- `service/AdminUserManageService.java` — 用户封禁/解封/配额调整（调用下游服务）
- `annotation/AdminLog.java` — 操作日志注解
- `aspect/AdminLogAspect.java` — AOP 切面（自动记录操作人/内容/结果/耗时）
- `controller/AdminAuthController.java` — /admin/api/v1/auth/login
- `controller/AdminModelController.java` — 模型管理（列表/熔断控制）
- `controller/AdminUserController.java` — 用户管理（封禁/解封/配额）
- `controller/AdminTaskController.java` — 任务监控（详情含原始错误/重试）
- `controller/AdminBillingController.java` — 账单查询
- `resources/db/migration/V1__create_admin_tables.sql` — admin_user + admin_operation_log
- `resources/application.yml` + `bootstrap.yml`
- `AdminAuthServiceTest.java` — 认证服务测试（4个用例）

---

## 关键设计决策

1. **独立 JWT Secret**：管理员使用 `ADMIN_JWT_SECRET` 环境变量，与 C 端 `JWT_SECRET` 完全隔离，防止 C 端 Token 越权访问管理接口
2. **AOP 操作日志**：`@AdminLog` 注解 + `AdminLogAspect` 切面，零侵入自动记录所有敏感操作，含请求参数脱敏（password 字段替换为 ***）
3. **RestTemplate + @LoadBalanced**：管理操作为同步调用，使用 RestTemplate 而非 WebClient，通过 Nacos 负载均衡访问下游服务
4. **角色分级**：SUPER_ADMIN / ADMIN / OPERATOR 三级角色，通过 Spring Security `@PreAuthorize` 可进一步细化权限
5. **初始管理员**：SQL 脚本预置 superadmin 账号，生产环境部署后应立即修改默认密码
