# U10(aigc-scheduler) 代码生成计划

**版本**: 1.0 | **日期**: 2026-04-27  
**工作单元**: U10 - aigc-scheduler（定时任务服务）  
**类型**: 独立微服务（Spring MVC + XXL-JOB）  
**端口**: 8087

---

## 单元上下文

### 依赖关系
- **依赖**: aigc-base (U1), aigc-common-tools (U2)
- **服务调用**: aigc-billing (U7), aigc-task (U5), aigc-model (U4)

### 关联用户故事
- **US-002**: 配额重置（周期性重置用户配额）
- **US-012**: 任务维护（超时扫描、僵尸清理、归档）

### 交付内容
1. XXL-JOB 执行器配置
2. `BillingSettlementJob`（日结/月结/配额重置）
3. `TaskMaintenanceJob`（超时扫描/僵尸清理/归档）
4. `ModelHealthCheckJob`（健康检查/熔断探测）
5. `ReportGenerationJob`（统计报表生成）
6. 分布式锁（Redis）防止重复执行

---

## 代码生成步骤

### 阶段1：项目结构与配置

- [x] **Step 1**: 创建 aigc-scheduler 模块 POM 文件
  - 继承父 POM
  - 添加 Spring Boot Web、XXL-JOB、Nacos、Redis、OpenFeign 依赖
  - 配置 Spring Boot Maven 插件

- [x] **Step 2**: 创建 Spring Boot 启动类
  - `AigcSchedulerApplication.java`
  - 启用 Feign 客户端、定时任务

- [x] **Step 3**: 创建配置文件
  - `application.yml`（端口8087、XXL-JOB执行器配置）
  - `bootstrap.yml`（Nacos配置中心）

### 阶段2：XXL-JOB 配置

- [x] **Step 4**: 创建 XXL-JOB 执行器配置类
  - `XxlJobConfig.java`
  - 配置执行器地址、AppName、日志路径

### 阶段3：Feign 客户端

- [x] **Step 5**: 创建 Feign 客户端接口
  - `BillingClient.java`（调用 aigc-billing 服务）
  - `TaskClient.java`（调用 aigc-task 服务）
  - `ModelClient.java`（调用 aigc-model 服务）

### 阶段4：分布式锁

- [x] **Step 6**: 创建分布式锁工具类
  - `DistributedLockService.java`
  - 基于 Redis SETNX 实现
  - 支持自动续期、超时释放

### 阶段5：定时任务实现

- [x] **Step 7**: 创建计费结算任务
  - `BillingSettlementJob.java`
  - 日结任务：`dailyBillingSettlement`
  - 月结任务：`monthlyBillingSettlement`
  - 配额重置：`resetPeriodQuota`

- [x] **Step 8**: 创建任务维护任务
  - `TaskMaintenanceJob.java`
  - 超时扫描：`scanTimeoutTasks`
  - 僵尸清理：`cleanZombieTasks`
  - 历史归档：`archiveHistoryData`

- [x] **Step 9**: 创建模型健康检查任务
  - `ModelHealthCheckJob.java`
  - 全量检查：`checkAllModels`
  - 熔断探测：`probeCircuitBreaker`

- [x] **Step 10**: 创建报表生成任务
  - `ReportGenerationJob.java`
  - 日报生成：`generateDailyReport`
  - 周报生成：`generateWeeklyReport`

### 阶段6：DTO 与常量

- [x] **Step 11**: 创建 DTO 类
  - `JobExecutionContext.java`（任务执行上下文）
  - `HealthCheckResult.java`（健康检查结果）
  - `SettlementResult.java`（结算结果）

- [x] **Step 12**: 创建常量类
  - `JobConstants.java`（任务名称、锁Key前缀）

### 阶段7：单元测试

- [x] **Step 13**: 创建单元测试
  - `BillingSettlementJobTest.java`
  - `TaskMaintenanceJobTest.java`
  - `ModelHealthCheckJobTest.java`
  - `DistributedLockServiceTest.java`

### 阶段8：文档

- [x] **Step 14**: 创建代码摘要文档
  - `aidlc-docs/construction/aigc-scheduler/code/code-summary.md`

---

## 文件清单

| 序号 | 文件路径 | 说明 |
|------|----------|------|
| 1 | `aigc-platform/aigc-scheduler/pom.xml` | Maven POM |
| 2 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/AigcSchedulerApplication.java` | 启动类 |
| 3 | `aigc-platform/aigc-scheduler/src/main/resources/application.yml` | 应用配置 |
| 4 | `aigc-platform/aigc-scheduler/src/main/resources/bootstrap.yml` | Nacos配置 |
| 5 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/config/XxlJobConfig.java` | XXL-JOB配置 |
| 6 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/client/BillingClient.java` | 计费服务客户端 |
| 7 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/client/TaskClient.java` | 任务服务客户端 |
| 8 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/client/ModelClient.java` | 模型服务客户端 |
| 9 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/service/DistributedLockService.java` | 分布式锁 |
| 10 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/job/BillingSettlementJob.java` | 计费结算任务 |
| 11 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/job/TaskMaintenanceJob.java` | 任务维护任务 |
| 12 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/job/ModelHealthCheckJob.java` | 模型健康检查 |
| 13 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/job/ReportGenerationJob.java` | 报表生成任务 |
| 14 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/dto/JobExecutionContext.java` | 执行上下文DTO |
| 15 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/dto/HealthCheckResult.java` | 健康检查结果DTO |
| 16 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/dto/SettlementResult.java` | 结算结果DTO |
| 17 | `aigc-platform/aigc-scheduler/src/main/java/com/aigc/scheduler/constant/JobConstants.java` | 常量类 |
| 18 | `aigc-platform/aigc-scheduler/src/test/java/com/aigc/scheduler/job/BillingSettlementJobTest.java` | 计费任务测试 |
| 19 | `aigc-platform/aigc-scheduler/src/test/java/com/aigc/scheduler/job/TaskMaintenanceJobTest.java` | 维护任务测试 |
| 20 | `aigc-platform/aigc-scheduler/src/test/java/com/aigc/scheduler/job/ModelHealthCheckJobTest.java` | 健康检查测试 |
| 21 | `aigc-platform/aigc-scheduler/src/test/java/com/aigc/scheduler/service/DistributedLockServiceTest.java` | 分布式锁测试 |
| 22 | `aidlc-docs/construction/aigc-scheduler/code/code-summary.md` | 代码摘要文档 |

---

## 预计工作量

- **文件数量**: 22 个
- **代码行数**: 约 1500 行
- **复杂度**: 中等

