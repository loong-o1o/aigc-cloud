# U5: aigc-task - NFR需求

**单元**: aigc-task | **日期**: 2026-04-27

---

| NFR维度 | 要求 | 实现方式 |
|---------|------|---------|
| **实时性** | SSE 状态推送延迟 < 1s | Sinks.Many 直接推送，无轮询 |
| **可靠性** | 消息不丢失 | RabbitMQ 持久化消息 + 死信队列 |
| **幂等性** | 重复消费不产生副作用 | Worker 消费前检查 Redis 状态 |
| **可扩展性** | Worker 水平扩展 | RabbitMQ 竞争消费，多实例自动分摊 |
| **断线重连** | SSE 断开后可恢复状态 | 重连时从 Redis 读取最新状态补发 |

## 技术栈决策

| 组件 | 选型 | 理由 |
|------|------|------|
| HTTP框架 | Spring WebFlux (Netty) | SSE 需要长连接，非阻塞 |
| SSE | Project Reactor Sinks.Many | 响应式多播，支持背压 |
| 消息队列 | Spring AMQP (RabbitMQ) | 可靠消息投递，死信队列，优先级队列 |
| 任务状态 | Redis Hash | 毫秒级读写，TTL 自动清理 |
| 持久化 | MySQL + MyBatis-Plus | 任务历史查询，运维排查 |
