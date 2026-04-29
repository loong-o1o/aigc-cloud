# U1: aigc-base - NFR需求

**单元**: aigc-base | **日期**: 2026-04-24

---

## NFR评估

aigc-base 是纯公共模块，无独立运行时，NFR需求体现在对所有依赖服务的影响：

| NFR维度 | 要求 | 实现方式 |
|---------|------|---------|
| **性能** | 零运行时开销（编译时依赖） | 避免重量级框架，工具类无状态 |
| **可维护性** | 高（所有服务依赖此模块） | 严格向后兼容，变更需全服务回归 |
| **可测试性** | 单元测试覆盖率 ≥ 80% | JUnit5 + Mockito |
| **兼容性** | 同时支持 WebFlux 和 Spring MVC | 条件装配（@ConditionalOnWebApplication） |
| **线程安全** | ThreadLocal 正确清理，防止内存泄漏 | 请求拦截器中 finally 块清理 |

## 技术栈决策

| 组件 | 选型 | 理由 |
|------|------|------|
| Java版本 | Java 17 | LTS版本，Record、sealed class支持 |
| Spring Boot | 3.2.x | 最新稳定版，原生支持WebFlux |
| MyBatis-Plus | 3.5.x | 多租户插件、逻辑删除、自动填充 |
| Jackson | 2.15.x | Spring Boot默认，性能优秀 |
| Lombok | 1.18.x | 减少样板代码 |
| Validation | Jakarta Validation 3.x | Spring Boot 3.x标准 |
