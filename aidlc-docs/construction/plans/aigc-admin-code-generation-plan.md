# U9: aigc-admin 代码生成计划

**单元**: aigc-admin（管理后台服务）  
**日期**: 2026-04-27  
**关联故事**: US-011、US-012、US-013、US-014  
**依赖**: U1(aigc-base)、U2(aigc-common-tools)

---

## 代码位置
- **应用代码**: `aigc-platform/aigc-admin/src/main/java/com/aigc/admin/`
- **配置文件**: `aigc-platform/aigc-admin/src/main/resources/`
- **测试代码**: `aigc-platform/aigc-admin/src/test/java/com/aigc/admin/`
- **文档**: `aidlc-docs/construction/aigc-admin/code/`

---

## 执行步骤

- [x] Step 1: 创建 aigc-admin 模块 POM
- [x] Step 2: 创建主启动类 + 管理员 JWT 认证配置
- [x] Step 3: 创建 AdminUser 实体 + Mapper + AdminAuthService（独立登录）
- [x] Step 4: 创建下游服务客户端（ModelAdminClient、TaskAdminClient、BillingAdminClient）
- [x] Step 5: 创建 AdminModelController（模型配置管理：CRUD + 热发布 + 熔断控制）
- [x] Step 6: 创建 AdminUserController（用户管理：封禁/解封/配额调整）
- [x] Step 7: 创建 AdminTaskController（任务监控：查询/重试/详情含原始错误）
- [x] Step 8: 创建 AdminBillingController（账单查询/用量明细/规则配置）
- [x] Step 9: 创建 AdminOperationLog 实体 + 操作日志切面（AOP）
- [x] Step 10: 创建 application.yml + bootstrap.yml
- [x] Step 11: 创建 MySQL Schema（admin_user、admin_operation_log）
- [x] Step 12: 创建单元测试（AdminAuthServiceTest）
- [x] Step 13: 生成代码摘要文档（code-summary.md）
