# AIGC创作平台 - 单元测试指南

**版本**: 1.0 | **日期**: 2026-04-27

---

## 概述

单元测试覆盖各模块的核心业务逻辑，使用 JUnit 5 + Mockito 框架。

---

## 执行单元测试

### 1. 运行所有单元测试

```bash
# 运行所有模块的单元测试
mvn test

# 或指定测试报告格式
mvn test -Dsurefire.reportFormat=plain
```

### 2. 运行单个模块测试

```bash
# 测试aigc-base模块
mvn test -pl aigc-base

# 测试aigc-common-tools模块
mvn test -pl aigc-common-tools

# 测试aigc-gateway模块
mvn test -pl aigc-gateway

# 测试aigc-model模块
mvn test -pl aigc-model

# 测试aigc-task模块
mvn test -pl aigc-task

# 测试aigc-file模块
mvn test -pl aigc-file

# 测试aigc-billing模块
mvn test -pl aigc-billing

# 测试aigc-business模块
mvn test -pl aigc-business

# 测试aigc-admin模块
mvn test -pl aigc-admin

# 测试aigc-scheduler模块
mvn test -pl aigc-scheduler
```

### 3. 运行特定测试类

```bash
# 运行单个测试类
mvn test -Dtest=DistributedLockServiceTest

# 运行多个测试类
mvn test -Dtest=BillingSettlementJobTest,TaskMaintenanceJobTest

# 运行匹配模式的测试
mvn test -Dtest=*JobTest
```

### 4. 运行特定测试方法

```bash
# 运行单个测试方法
mvn test -Dtest=BillingSettlementJobTest#dailySettlement_Success
```

---

## 测试覆盖率

### 生成覆盖率报告

```bash
# 使用JaCoCo生成覆盖率报告
mvn clean test jacoco:report

# 报告位置
# target/site/jacoco/index.html
```

### 覆盖率目标

| 模块 | 行覆盖率目标 | 分支覆盖率目标 |
|------|-------------|---------------|
| aigc-base | ≥80% | ≥70% |
| aigc-common-tools | ≥85% | ≥75% |
| aigc-gateway | ≥70% | ≥60% |
| aigc-model | ≥75% | ≥65% |
| aigc-task | ≥75% | ≥65% |
| aigc-file | ≥80% | ≥70% |
| aigc-billing | ≥80% | ≥70% |
| aigc-business | ≥70% | ≥60% |
| aigc-admin | ≥70% | ≥60% |
| aigc-scheduler | ≥75% | ≥65% |

---

## 各模块测试清单

### aigc-base

| 测试类 | 测试内容 | 测试数量 |
|--------|----------|----------|
| ResultTest | 统一响应体构建 | 5 |
| BizExceptionTest | 业务异常处理 | 4 |
| TenantContextTest | 租户上下文 | 3 |
| UserContextTest | 用户上下文 | 3 |

### aigc-common-tools

| 测试类 | 测试内容 | 测试数量 |
|--------|----------|----------|
| SnowflakeIdGeneratorTest | 雪花算法ID生成 | 5 |
| CryptoUtilsTest | 加解密工具 | 8 |
| JwtUtilsTest | JWT工具 | 6 |
| JsonUtilsTest | JSON工具 | 5 |
| DateTimeUtilsTest | 日期时间工具 | 4 |

### aigc-gateway

| 测试类 | 测试内容 | 测试数量 |
|--------|----------|----------|
| GatewayAuthFilterTest | JWT认证过滤器 | 6 |
| RateLimitFilterTest | 限流过滤器 | 4 |

### aigc-model

| 测试类 | 测试内容 | 测试数量 |
|--------|----------|----------|
| ModelGatewayServiceTest | 统一调用接口 | 8 |
| ModelAdapterFactoryTest | 适配器工厂 | 4 |
| ModelRouterServiceTest | 路由服务 | 5 |
| ModelConfigServiceTest | 配置管理 | 6 |

### aigc-task

| 测试类 | 测试内容 | 测试数量 |
|--------|----------|----------|
| TaskServiceTest | 任务核心服务 | 8 |
| TaskSseServiceTest | SSE推送服务 | 5 |
| TaskWorkerTest | MQ消费者 | 6 |
| TaskErrorRecorderTest | 错误记录 | 4 |

### aigc-file

| 测试类 | 测试内容 | 测试数量 |
|--------|----------|----------|
| FileStorageServiceTest | 文件存储服务 | 6 |
| TosClientWrapperTest | TOS客户端封装 | 4 |

### aigc-billing

| 测试类 | 测试内容 | 测试数量 |
|--------|----------|----------|
| BillingServiceTest | 计费核心服务 | 7 |
| BillingStrategyFactoryTest | 计费策略工厂 | 4 |
| QuotaServiceTest | 配额管理 | 5 |
| QuotaCheckServiceTest | 配额校验 | 4 |

### aigc-business

| 测试类 | 测试内容 | 测试数量 |
|--------|----------|----------|
| TextCreationServiceTest | 文本创作服务 | 5 |
| ImageCreationServiceTest | 图像创作服务 | 5 |
| UserServiceTest | 用户服务 | 6 |
| WorksServiceTest | 作品库服务 | 5 |

### aigc-admin

| 测试类 | 测试内容 | 测试数量 |
|--------|----------|----------|
| AdminModelServiceTest | 模型管理服务 | 5 |
| AdminUserServiceTest | 用户管理服务 | 5 |
| AdminTaskServiceTest | 任务管理服务 | 4 |

### aigc-scheduler

| 测试类 | 测试内容 | 测试数量 |
|--------|----------|----------|
| BillingSettlementJobTest | 计费结算任务 | 6 |
| TaskMaintenanceJobTest | 任务维护任务 | 5 |
| ModelHealthCheckJobTest | 模型健康检查 | 5 |
| DistributedLockServiceTest | 分布式锁服务 | 7 |

---

## 测试结果查看

### 控制台输出

```
[INFO] Tests run: 150, Failures: 0, Errors: 0, Skipped: 0
```

### 测试报告

```bash
# Surefire报告位置
target/surefire-reports/

# 查看测试报告
open target/surefire-reports/index.html
```

---

## 修复失败的测试

### 1. 查看失败详情

```bash
# 查看失败测试的详细输出
mvn test -Dsurefire.useFile=false
```

### 2. 调试单个测试

```bash
# 以调试模式运行测试
mvn test -Dtest=FailingTest -Dmaven.surefire.debug
# 然后在IDE中连接到5005端口进行调试
```

### 3. 常见问题

**Mock对象未正确配置**:
```java
// 确保使用@Mock注解并初始化
@ExtendWith(MockitoExtension.class)
class MyTest {
    @Mock
    private MyDependency dependency;
    
    @InjectMocks
    private MyService service;
}
```

**异步测试超时**:
```java
// 使用StepVerifier测试响应式代码
StepVerifier.create(mono)
    .expectNext(expected)
    .verifyComplete();
```

---

## 下一步

单元测试通过后，请继续：
- [集成测试指南](integration-test-instructions.md)
