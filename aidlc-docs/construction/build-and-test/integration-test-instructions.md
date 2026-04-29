# AIGC创作平台 - 集成测试指南

**版本**: 1.0 | **日期**: 2026-04-27

---

## 概述

集成测试验证各微服务之间的交互是否正确，包括服务调用、消息队列、数据库操作等。

---

## 测试环境准备

### 1. 启动基础设施

```bash
# 使用Docker Compose启动测试环境
docker-compose -f docker-compose-test.yml up -d

# 或手动启动各组件
# MySQL
docker run -d --name mysql-test -p 3306:3306 \
  -e MYSQL_ROOT_PASSWORD=test123 \
  -e MYSQL_DATABASE=aigc_test \
  mysql:8.0

# Redis
docker run -d --name redis-test -p 6379:6379 redis:7

# RabbitMQ
docker run -d --name rabbitmq-test -p 5672:5672 -p 15672:15672 \
  rabbitmq:3-management

# MongoDB
docker run -d --name mongo-test -p 27017:27017 mongo:6

# Nacos
docker run -d --name nacos-test -p 8848:8848 \
  -e MODE=standalone \
  nacos/nacos-server:v2.3.0
```

### 2. 初始化测试数据库

```bash
# 执行数据库初始化脚本
mysql -h localhost -u root -ptest123 aigc_test < scripts/init-test-db.sql
```

### 3. 配置测试环境变量

```bash
export SPRING_PROFILES_ACTIVE=test
export NACOS_SERVER_ADDR=localhost:8848
export MYSQL_HOST=localhost
export REDIS_HOST=localhost
export RABBITMQ_HOST=localhost
export MONGODB_URI=mongodb://localhost:27017/aigc_test
```

---

## 集成测试场景

### 场景1：用户注册 → 配额初始化

**测试流程**:
1. 用户通过 aigc-business 注册
2. aigc-billing 自动初始化用户配额
3. 验证配额数据正确

**测试步骤**:
```bash
# 1. 启动服务
java -jar aigc-business/target/aigc-business-1.0.0-SNAPSHOT.jar &
java -jar aigc-billing/target/aigc-billing-1.0.0-SNAPSHOT.jar &

# 2. 等待服务启动
sleep 30

# 3. 发送注册请求
curl -X POST http://localhost:8081/api/v1/user/register \
  -H "Content-Type: application/json" \
  -d '{
    "username": "testuser",
    "password": "Test123456",
    "email": "test@example.com"
  }'

# 4. 验证配额初始化
curl http://localhost:8084/internal/billing/quota/status?userId=1
```

**预期结果**:
- 用户注册成功，返回用户ID
- 配额记录自动创建
- 默认配额值正确

---

### 场景2：任务提交 → 模型调用 → 结果返回

**测试流程**:
1. 用户通过 aigc-business 提交图像生成任务
2. aigc-task 创建任务并入队
3. aigc-model 执行模型调用
4. 结果通过 SSE 推送给用户

**测试步骤**:
```bash
# 1. 启动相关服务
java -jar aigc-gateway/target/aigc-gateway-1.0.0-SNAPSHOT.jar &
java -jar aigc-business/target/aigc-business-1.0.0-SNAPSHOT.jar &
java -jar aigc-task/target/aigc-task-1.0.0-SNAPSHOT.jar &
java -jar aigc-model/target/aigc-model-1.0.0-SNAPSHOT.jar &

# 2. 获取认证Token
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/user/login \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"Test123456"}' | jq -r '.data.token')

# 3. 提交图像生成任务
TASK_ID=$(curl -s -X POST http://localhost:8080/api/v1/creation/image \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d '{
    "prompt": "A beautiful sunset over mountains",
    "modelId": "doubao-image-v1",
    "width": 1024,
    "height": 1024
  }' | jq -r '.data.taskId')

echo "Task ID: $TASK_ID"

# 4. 订阅SSE获取任务状态
curl -N http://localhost:8080/api/v1/creation/image/$TASK_ID/status \
  -H "Authorization: Bearer $TOKEN" \
  -H "Accept: text/event-stream"
```

**预期结果**:
- 任务创建成功，返回taskId
- SSE推送状态变化：PENDING → PROCESSING → SUCCESS
- 最终返回生成的图像URL

---

### 场景3：计费事件 → 用量记录 → 配额扣减

**测试流程**:
1. 模型调用完成后发送计费事件
2. aigc-billing 消费事件并记录用量
3. 用户配额相应扣减

**测试步骤**:
```bash
# 1. 启动服务
java -jar aigc-billing/target/aigc-billing-1.0.0-SNAPSHOT.jar &
java -jar aigc-model/target/aigc-model-1.0.0-SNAPSHOT.jar &

# 2. 查询初始配额
INITIAL_QUOTA=$(curl -s http://localhost:8084/internal/billing/quota/status?userId=1 \
  | jq '.data.remainingQuota')
echo "Initial Quota: $INITIAL_QUOTA"

# 3. 触发模型调用（会产生计费事件）
curl -X POST http://localhost:8082/internal/model/text/generate \
  -H "Content-Type: application/json" \
  -d '{
    "userId": 1,
    "tenantId": 1,
    "modelId": "doubao-text-v1",
    "prompt": "Hello, world!"
  }'

# 4. 等待计费事件处理
sleep 5

# 5. 查询更新后的配额
FINAL_QUOTA=$(curl -s http://localhost:8084/internal/billing/quota/status?userId=1 \
  | jq '.data.remainingQuota')
echo "Final Quota: $FINAL_QUOTA"
```

**预期结果**:
- 用量记录正确写入数据库
- 配额扣减金额正确
- 计费策略正确应用

---

### 场景4：定时任务 → 服务调用

**测试流程**:
1. aigc-scheduler 执行超时扫描任务
2. 调用 aigc-task 获取超时任务列表
3. 批量标记超时任务

**测试步骤**:
```bash
# 1. 启动服务
java -jar aigc-task/target/aigc-task-1.0.0-SNAPSHOT.jar &
java -jar aigc-scheduler/target/aigc-scheduler-1.0.0-SNAPSHOT.jar &

# 2. 创建一个模拟超时任务（直接插入数据库）
mysql -h localhost -u root -ptest123 aigc_test -e "
INSERT INTO task_image (task_id, user_id, status, create_time) 
VALUES ('timeout-test-001', 1, 'PROCESSING', DATE_SUB(NOW(), INTERVAL 1 HOUR));
"

# 3. 手动触发超时扫描（通过XXL-JOB Admin或直接调用）
curl -X POST http://localhost:8087/job/trigger/scanTimeoutTasks

# 4. 验证任务状态已更新
mysql -h localhost -u root -ptest123 aigc_test -e "
SELECT task_id, status FROM task_image WHERE task_id = 'timeout-test-001';
"
```

**预期结果**:
- 超时任务被正确识别
- 任务状态更新为 TIMEOUT
- 错误信息正确记录

---

### 场景5：网关认证 → 服务路由

**测试流程**:
1. 请求通过 aigc-gateway
2. JWT认证验证
3. 路由到正确的下游服务

**测试步骤**:
```bash
# 1. 启动网关和业务服务
java -jar aigc-gateway/target/aigc-gateway-1.0.0-SNAPSHOT.jar &
java -jar aigc-business/target/aigc-business-1.0.0-SNAPSHOT.jar &

# 2. 测试无Token访问（应被拒绝）
curl -i http://localhost:8080/api/v1/user/profile
# 预期: 401 Unauthorized

# 3. 获取Token
TOKEN=$(curl -s -X POST http://localhost:8080/api/v1/user/login \
  -H "Content-Type: application/json" \
  -d '{"username":"testuser","password":"Test123456"}' | jq -r '.data.token')

# 4. 带Token访问（应成功）
curl -i http://localhost:8080/api/v1/user/profile \
  -H "Authorization: Bearer $TOKEN"
# 预期: 200 OK

# 5. 测试限流（快速发送多个请求）
for i in {1..100}; do
  curl -s -o /dev/null -w "%{http_code}\n" \
    http://localhost:8080/api/v1/user/profile \
    -H "Authorization: Bearer $TOKEN"
done | sort | uniq -c
# 预期: 部分请求返回429
```

**预期结果**:
- 无Token请求被拒绝
- 有效Token请求正确路由
- 限流机制正常工作

---

## 运行集成测试

### 使用Maven运行

```bash
# 运行所有集成测试
mvn verify -Pintegration-test

# 运行特定集成测试
mvn verify -Pintegration-test -Dit.test=UserRegistrationIT
```

### 使用测试脚本

```bash
# 运行集成测试脚本
./scripts/run-integration-tests.sh

# 查看测试报告
open target/failsafe-reports/index.html
```

---

## 清理测试环境

```bash
# 停止所有服务
pkill -f "aigc-.*SNAPSHOT.jar"

# 停止Docker容器
docker-compose -f docker-compose-test.yml down

# 清理测试数据
mysql -h localhost -u root -ptest123 -e "DROP DATABASE IF EXISTS aigc_test;"
```

---

## 下一步

集成测试通过后，请继续：
- [性能测试指南](performance-test-instructions.md)
