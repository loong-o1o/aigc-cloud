# U10(aigc-scheduler) 代码摘要

**版本**: 1.0 | **日期**: 2026-04-27  
**工作单元**: U10 - aigc-scheduler（定时任务服务）

---

## 模块概述

aigc-scheduler 是基于 XXL-JOB 的分布式定时任务服务，负责执行平台的各类周期性任务：

- **计费结算**: 日结/月结/配额重置
- **任务维护**: 超时扫描/僵尸清理/历史归档
- **模型健康检查**: 全量检查/熔断探测
- **报表生成**: 日报/周报

---

## 技术栈

| 组件 | 技术选型 |
|------|----------|
| 框架 | Spring Boot 3.2.5 + Spring MVC |
| 定时任务 | XXL-JOB 2.4.1 |
| 服务发现 | Nacos |
| 服务调用 | OpenFeign + LoadBalancer |
| 分布式锁 | Redis (SETNX + Lua脚本) |
| 端口 | 8087 |

---

## 目录结构

```
aigc-scheduler/
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/aigc/scheduler/
    │   │   ├── AigcSchedulerApplication.java    # 启动类
    │   │   ├── config/
    │   │   │   └── XxlJobConfig.java            # XXL-JOB执行器配置
    │   │   ├── client/
    │   │   │   ├── BillingClient.java           # 计费服务Feign客户端
    │   │   │   ├── TaskClient.java              # 任务服务Feign客户端
    │   │   │   └── ModelClient.java             # 模型服务Feign客户端
    │   │   ├── service/
    │   │   │   └── DistributedLockService.java  # 分布式锁服务
    │   │   ├── job/
    │   │   │   ├── BillingSettlementJob.java    # 计费结算任务
    │   │   │   ├── TaskMaintenanceJob.java      # 任务维护任务
    │   │   │   ├── ModelHealthCheckJob.java     # 模型健康检查任务
    │   │   │   └── ReportGenerationJob.java     # 报表生成任务
    │   │   ├── dto/
    │   │   │   ├── JobExecutionContext.java     # 任务执行上下文
    │   │   │   ├── HealthCheckResult.java       # 健康检查结果
    │   │   │   └── SettlementResult.java        # 结算结果
    │   │   └── constant/
    │   │       └── JobConstants.java            # 常量定义
    │   └── resources/
    │       ├── application.yml                  # 应用配置
    │       └── bootstrap.yml                    # Nacos配置
    └── test/java/com/aigc/scheduler/
        ├── job/
        │   ├── BillingSettlementJobTest.java
        │   ├── TaskMaintenanceJobTest.java
        │   └── ModelHealthCheckJobTest.java
        └── service/
            └── DistributedLockServiceTest.java
```

---

## 核心组件

### 1. 定时任务

| 任务类 | XXL-JOB Handler | 功能 | 建议调度 |
|--------|-----------------|------|----------|
| BillingSettlementJob | dailyBillingSettlement | 日结算 | 每天 01:00 |
| BillingSettlementJob | monthlyBillingSettlement | 月结算 | 每月1号 02:00 |
| BillingSettlementJob | resetPeriodQuota | 配额重置 | 每月1号 03:00 |
| TaskMaintenanceJob | scanTimeoutTasks | 超时扫描 | 每5分钟 |
| TaskMaintenanceJob | cleanZombieTasks | 僵尸清理 | 每小时 |
| TaskMaintenanceJob | archiveHistoryData | 历史归档 | 每天 04:00 |
| ModelHealthCheckJob | checkAllModels | 健康检查 | 每5分钟 |
| ModelHealthCheckJob | probeCircuitBreaker | 熔断探测 | 每30秒 |
| ReportGenerationJob | generateDailyReport | 日报生成 | 每天 06:00 |
| ReportGenerationJob | generateWeeklyReport | 周报生成 | 每周一 07:00 |

### 2. 分布式锁

`DistributedLockService` 基于 Redis 实现，特性：

- **SETNX + 过期时间**: 防止死锁
- **Lua脚本释放**: 只有持有者才能释放
- **自动续期**: 防止任务执行时间超过锁超时
- **可重入**: 支持同一线程多次获取

```java
// 使用示例
lockService.executeWithLock("daily-settlement:2026-04-27", () -> {
    // 执行结算逻辑
});
```

### 3. Feign 客户端

| 客户端 | 目标服务 | 主要接口 |
|--------|----------|----------|
| BillingClient | aigc-billing | 日结算、月结算、配额重置 |
| TaskClient | aigc-task | 超时扫描、僵尸清理、归档 |
| ModelClient | aigc-model | 健康检查、熔断探测 |

---

## 配置说明

### XXL-JOB 配置

```yaml
xxl:
  job:
    admin:
      addresses: http://localhost:8080/xxl-job-admin
    executor:
      appname: aigc-scheduler-executor
      port: 9999
      logpath: ./logs/xxl-job
```

### 分布式锁配置

```yaml
distributed-lock:
  default-timeout: 300      # 锁默认超时（秒）
  renew-interval: 100       # 续期间隔（秒）
  key-prefix: "aigc:scheduler:lock:"
```

---

## 关联用户故事

| 故事ID | 故事名称 | 实现任务 |
|--------|----------|----------|
| US-002 | 配额管理 | resetPeriodQuota |
| US-012 | 任务监控 | scanTimeoutTasks, cleanZombieTasks, archiveHistoryData |

---

## 部署注意事项

1. **XXL-JOB Admin**: 需要先部署 XXL-JOB 调度中心
2. **执行器注册**: 在调度中心注册执行器 `aigc-scheduler-executor`
3. **任务配置**: 在调度中心配置各任务的 CRON 表达式
4. **Redis**: 确保 Redis 可用（分布式锁依赖）
5. **服务依赖**: 确保 aigc-billing、aigc-task、aigc-model 服务可用

---

## 文件清单

| 序号 | 文件 | 类型 |
|------|------|------|
| 1 | pom.xml | 配置 |
| 2 | AigcSchedulerApplication.java | 启动类 |
| 3 | application.yml | 配置 |
| 4 | bootstrap.yml | 配置 |
| 5 | XxlJobConfig.java | 配置类 |
| 6 | BillingClient.java | Feign客户端 |
| 7 | TaskClient.java | Feign客户端 |
| 8 | ModelClient.java | Feign客户端 |
| 9 | DistributedLockService.java | 服务类 |
| 10 | BillingSettlementJob.java | 任务类 |
| 11 | TaskMaintenanceJob.java | 任务类 |
| 12 | ModelHealthCheckJob.java | 任务类 |
| 13 | ReportGenerationJob.java | 任务类 |
| 14 | JobExecutionContext.java | DTO |
| 15 | HealthCheckResult.java | DTO |
| 16 | SettlementResult.java | DTO |
| 17 | JobConstants.java | 常量类 |
| 18 | BillingSettlementJobTest.java | 测试 |
| 19 | TaskMaintenanceJobTest.java | 测试 |
| 20 | ModelHealthCheckJobTest.java | 测试 |
| 21 | DistributedLockServiceTest.java | 测试 |

**总计**: 21 个文件
