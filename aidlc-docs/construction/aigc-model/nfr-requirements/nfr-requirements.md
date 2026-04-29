# U4: aigc-model - NFR需求

**单元**: aigc-model | **日期**: 2026-04-27

---

## NFR评估

aigc-model 是平台核心能力中台，NFR要求极高：

| NFR维度 | 要求 | 实现方式 |
|---------|------|---------|
| **性能** | 文本流式首Token延迟 < 500ms（网络延迟除外） | WebFlux 非阻塞，WebClient 连接池复用 |
| **可靠性** | 单模型故障不影响其他模型 | 熔断隔离 + 备用模型切换 |
| **安全性** | API Key 不明文存储 | AES-GCM 加密存储，运行时解密 |
| **可扩展性** | 新增厂商无需修改核心代码 | 适配器模式 + 工厂注册 |
| **可观测性** | 完整调用链路记录 | MongoDB 调用日志 + TraceId |
| **容错性** | 网络抖动自动重试 | Reactor retryWhen + 指数退避 |

## 技术栈决策

| 组件 | 选型 | 理由 |
|------|------|------|
| HTTP框架 | Spring WebFlux (Netty) | 非阻塞，适合大量并发的模型调用 |
| HTTP客户端 | WebClient (Reactor Netty) | 响应式，支持流式响应，连接池复用 |
| 熔断 | Redis 状态存储 + 自定义熔断逻辑 | 多实例共享熔断状态，避免各实例独立熔断 |
| 重试 | Reactor retryWhen | 与 WebFlux 原生集成，支持指数退避 |
| 调用日志 | MongoDB | 文档型，适合存储结构不固定的调用参数 |
| 配置缓存 | Redis | 热点配置缓存，减少 MySQL 查询 |
| API Key 加密 | AES-GCM (aigc-common-tools CryptoUtils) | 复用已有工具，GCM 模式防篡改 |
