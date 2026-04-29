# AIGC创作平台 - 组件依赖关系

**版本**: 1.0 | **日期**: 2026-04-24

---

## 一、依赖矩阵

| 调用方 \ 被调用方 | gateway | business | model | task | billing | file | admin | scheduler | base | tools |
|-----------------|---------|----------|-------|------|---------|------|-------|-----------|------|-------|
| **gateway**     | —       | 路由      | 路由  | 路由 | —       | —    | 路由  | —         | ✓    | ✓     |
| **business**    | —       | —        | WebClient | WebClient | Feign | Feign | — | — | ✓ | ✓ |
| **model**       | —       | —        | —     | —    | MQ事件  | —    | —     | —         | ✓    | ✓     |
| **task**        | —       | —        | WebClient | — | MQ事件 | Feign | — | — | ✓ | ✓ |
| **billing**     | —       | —        | —     | —    | —       | —    | —     | —         | ✓    | ✓     |
| **file**        | —       | —        | —     | —    | —       | —    | —     | —         | ✓    | ✓     |
| **admin**       | —       | —        | Feign | Feign | Feign | —   | —     | —         | ✓    | ✓     |
| **scheduler**   | —       | —        | Feign | Feign | Feign | —   | —     | —         | ✓    | ✓     |

> ✓ = Maven模块依赖（编译时）  
> WebClient = 响应式HTTP调用（运行时）  
> Feign = 同步HTTP调用（运行时）  
> MQ事件 = 通过RabbitMQ异步通信（运行时）  
> 路由 = Spring Cloud Gateway路由转发（运行时）

---

## 二、服务间通信详细说明

### 2.1 同步调用链（WebClient / Feign）

```
客户端
  |
  v
[aigc-gateway]
  |-- 路由 --> [aigc-business]
  |              |-- WebClient --> [aigc-model]      (模型调用，响应式)
  |              |-- WebClient --> [aigc-task]       (任务提交，响应式)
  |              |-- Feign    --> [aigc-billing]     (配额检查，同步)
  |              |-- Feign    --> [aigc-file]        (文件URL获取，同步)
  |
  |-- 路由 --> [aigc-task]
  |              |-- WebClient --> [aigc-model]      (Worker调用模型，响应式)
  |              |-- Feign    --> [aigc-file]        (上传结果文件，同步)
  |
  |-- 路由 --> [aigc-admin]
  |              |-- Feign    --> [aigc-model]       (模型配置管理)
  |              |-- Feign    --> [aigc-billing]     (账单查询)
  |              |-- Feign    --> [aigc-task]        (任务监控)
  |
  |-- 路由 --> [aigc-billing]  (配额查询，直接路由)
```

### 2.2 异步消息通信（RabbitMQ）

```
[aigc-model]  --发布--> [billing.usage.exchange]
                              |
                              v
                        [aigc-billing]  (消费计费事件，记录用量)

[aigc-business] --发布--> [task.created.exchange]
                              |
                              v
                        [aigc-task]  (消费任务，开始处理)

[aigc-task]  --发布--> [task.status.exchange]
                              |
                              v
                        [aigc-business]  (消费状态变更，推送SSE)

[aigc-scheduler] --发布--> [notification.exchange]
                              |
                              v
                        [aigc-business]  (消费通知，推送站内消息)
```

### 2.3 Nacos 配置中心通信

```
[aigc-admin]  --写入配置--> [Nacos Config]
                                  |
                          热加载通知（长轮询）
                                  |
                    +-------------+-------------+
                    |             |             |
              [aigc-model]  [aigc-gateway]  [aigc-billing]
              (模型配置)    (路由规则)      (计费规则)
```

---

## 三、数据存储归属

| 存储 | 归属服务 | 存储内容 |
|------|---------|---------|
| **MySQL - aigc_business** | aigc-business | 用户表、作品表、通知表 |
| **MySQL - aigc_model** | aigc-model | 模型配置表、参数映射表、版本表 |
| **MySQL - aigc_task** | aigc-task | 任务记录表（文本/图像/音频/视频分表） |
| **MySQL - aigc_billing** | aigc-billing | 账单表、配额表、计费规则表 |
| **MySQL - aigc_file** | aigc-file | 文件元数据表 |
| **MySQL - aigc_admin** | aigc-admin | 管理员表、操作日志表、系统配置表 |
| **Redis** | 共享 | 任务状态（task:）、限流计数（rate:）、会话（session:）、配额缓存（quota:） |
| **MongoDB** | aigc-model | 模型调用日志（含原始请求/响应、错误信息） |
| **火山云TOS** | aigc-file | 图像/音频/视频媒体文件 |

---

## 四、关键数据流

### 4.1 文本生成（流式）数据流

```
用户 --[HTTP/SSE]--> gateway --[路由]--> business
  business --[WebClient Flux<String>]--> model
    model --[WebClient SSE Stream]--> 第三方API（豆包/GPT等）
    model <--[逐Token响应]-- 第三方API
    model --[发布计费事件]--> RabbitMQ
  business <--[Flux<String> 背压]--> model
用户 <--[SSE逐Token推送]-- business
```

### 4.2 图像生成（异步）数据流

```
用户 --[HTTP POST]--> gateway --> business
  business --[生成taskId]--> task
  task --[入队]--> RabbitMQ
business --[返回taskId]--> 用户

用户 --[SSE订阅 /task/{taskId}/stream]--> business
  business --[注册SSE Sink]-- Redis(task状态)

RabbitMQ --> task(Worker消费)
  task --[WebClient]--> model --> 第三方图像API
  task <--[图像URL]-- 第三方API
  task --[上传图像]--> file --> 火山云TOS
  task --[更新状态]--> Redis
  task --[推送SSE事件]--> SSE Sink

SSE Sink --[推送]--> business --[SSE]--> 用户
```

---

## 五、Maven 模块依赖树

```
aigc-platform (父POM)
├── aigc-base                    (无外部服务依赖)
├── aigc-common-tools            (无外部服务依赖)
├── aigc-gateway                 (依赖: base, tools)
├── aigc-model                   (依赖: base, tools)
├── aigc-task                    (依赖: base, tools)
├── aigc-billing                 (依赖: base, tools)
├── aigc-file                    (依赖: base, tools)
├── aigc-business                (依赖: base, tools)
├── aigc-admin                   (依赖: base, tools)
└── aigc-scheduler               (依赖: base, tools)
```

> 注意：各微服务之间**不通过Maven依赖**，只通过HTTP（WebClient/Feign）或MQ通信，保持服务边界清晰。
