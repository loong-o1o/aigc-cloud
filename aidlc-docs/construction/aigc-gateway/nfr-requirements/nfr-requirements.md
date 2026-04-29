# U3: aigc-gateway - NFR需求

**单元**: aigc-gateway | **日期**: 2026-04-27

---

## NFR评估

aigc-gateway 是所有流量的入口，NFR要求最高：

| NFR维度 | 要求 | 实现方式 |
|---------|------|---------|
| **性能** | P99 延迟 < 10ms（网关自身开销） | Spring Cloud Gateway 基于 Netty 非阻塞，过滤器链轻量 |
| **高可用** | 99.99% 可用性 | 无状态设计，多实例部署，Redis 连接池 |
| **安全性** | JWT 防篡改，防重放 | HMAC-SHA256 签名验证，Token 过期机制 |
| **限流精度** | 原子性计数，无竞态 | Redis Lua 脚本原子操作 |
| **可观测性** | 请求日志、TraceId 全链路 | TraceId 注入，Actuator 健康检查 |
| **可配置性** | 限流参数热更新 | Nacos Config 动态刷新 |

## 技术栈决策

| 组件 | 选型 | 理由 |
|------|------|------|
| 网关框架 | Spring Cloud Gateway 4.x | 基于 WebFlux/Netty，非阻塞，性能优秀 |
| 服务发现 | Spring Cloud Alibaba Nacos | 与整体架构一致 |
| 限流存储 | Spring Data Redis (Lettuce) | 响应式 Redis 客户端，与 WebFlux 兼容 |
| JWT 验证 | aigc-common-tools JwtUtils | 复用已有工具，避免重复引入 JJWT |
| 配置中心 | Nacos Config | 动态刷新限流参数和白名单 |
| 健康检查 | Spring Boot Actuator | 标准化健康端点 |
