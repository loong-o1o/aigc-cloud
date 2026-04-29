# U1: aigc-base 代码生成计划

**单元**: aigc-base（基础模块）  
**日期**: 2026-04-24  
**关联故事**: 所有故事（基础设施）

---

## 代码位置
- **应用代码**: `aigc-platform/aigc-base/src/main/java/com/aigc/base/`
- **测试代码**: `aigc-platform/aigc-base/src/test/java/com/aigc/base/`
- **文档**: `aidlc-docs/construction/aigc-base/code/`

---

## 执行步骤

- [x] Step 1: 创建父POM（aigc-platform/pom.xml）
- [x] Step 2: 创建 aigc-base 模块 POM
- [x] Step 3: 生成统一响应体（Result、ErrorCode）
- [x] Step 4: 生成业务异常类（BizException及子类）
- [x] Step 5: 生成公共实体基类（BaseEntity、BaseTenantEntity、BasePageQuery）
- [x] Step 6: 生成上下文类（TenantContext、UserContext、ReactiveUserContext）
- [x] Step 7: 生成公共枚举（TaskStatus、ModelType、BillingMode等）
- [x] Step 8: 生成公共常量（CacheKeyConstants、MqConstants）
- [x] Step 9: 生成MyBatis-Plus公共配置
- [x] Step 10: 生成Redis公共配置
- [x] Step 11: 生成Jackson公共配置
- [x] Step 12: 生成全局异常处理器（WebFlux版 + MVC版）
- [x] Step 13: 生成领域事件基类（DomainEvent、MqMessage、EventPublisher）
- [x] Step 14: 生成单元测试
- [x] Step 15: 生成代码摘要文档
