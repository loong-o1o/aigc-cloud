# AIGC创作平台 - 性能测试指南

**版本**: 1.0 | **日期**: 2026-04-27

---

## 概述

性能测试验证系统在预期负载下的响应时间、吞吐量和稳定性。

---

## 性能要求

根据需求文档，系统需满足以下性能指标：

| 指标 | 目标值 | 说明 |
|------|--------|------|
| 并发用户 | 1,000 | 同时在线用户数 |
| QPS | 100-1,000 | 每秒请求数 |
| 响应时间(P95) | < 500ms | 95%请求响应时间 |
| 响应时间(P99) | < 1000ms | 99%请求响应时间 |
| 错误率 | < 0.1% | 请求失败比例 |
| 可用性 | 99.9% | 系统可用时间比例 |

---

## 测试工具

推荐使用以下工具：

- **JMeter**: Apache JMeter 5.6+
- **k6**: Grafana k6
- **wrk**: HTTP基准测试工具
- **Gatling**: 高性能负载测试

---

## 测试环境准备

### 1. 部署测试环境

```bash
# 使用与生产环境相似的配置
# 建议使用独立的性能测试环境

# 服务配置
# - 每个服务2个实例
# - 4核8G配置
# - 使用负载均衡

# 数据库配置
# - MySQL: 8核16G
# - Redis: 4核8G集群
# - MongoDB: 4核8G副本集
```

### 2. 准备测试数据

```bash
# 生成测试用户数据
mysql -h $MYSQL_HOST -u root -p$MYSQL_PASSWORD aigc_perf < scripts/perf-test-data.sql

# 预热缓存
curl http://localhost:8080/api/v1/warmup
```

### 3. 配置监控

```bash
# 启动Prometheus + Grafana监控
docker-compose -f docker-compose-monitoring.yml up -d

# 访问Grafana
open http://localhost:3000
```

---

## 测试场景

### 场景1：用户登录压测

**目标**: 验证认证服务的并发处理能力

**JMeter配置**:
```xml
<!-- 线程组配置 -->
<ThreadGroup>
  <stringProp name="ThreadGroup.num_threads">500</stringProp>
  <stringProp name="ThreadGroup.ramp_time">60</stringProp>
  <stringProp name="ThreadGroup.duration">300</stringProp>
</ThreadGroup>
```

**k6脚本**:
```javascript
// login-test.js
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '1m', target: 100 },  // 预热
    { duration: '3m', target: 500 },  // 压力测试
    { duration: '1m', target: 0 },    // 冷却
  ],
  thresholds: {
    http_req_duration: ['p(95)<500', 'p(99)<1000'],
    http_req_failed: ['rate<0.01'],
  },
};

export default function () {
  const payload = JSON.stringify({
    username: `user_${__VU}`,
    password: 'Test123456',
  });

  const params = {
    headers: { 'Content-Type': 'application/json' },
  };

  const res = http.post('http://localhost:8080/api/v1/user/login', payload, params);
  
  check(res, {
    'status is 200': (r) => r.status === 200,
    'has token': (r) => JSON.parse(r.body).data.token !== undefined,
  });

  sleep(1);
}
```

**执行**:
```bash
k6 run login-test.js
```

**预期结果**:
- P95响应时间 < 200ms
- 错误率 < 0.1%
- 吞吐量 > 500 req/s

---

### 场景2：文本生成API压测

**目标**: 验证文本生成接口的并发处理能力

**k6脚本**:
```javascript
// text-generation-test.js
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '1m', target: 50 },
    { duration: '5m', target: 200 },
    { duration: '1m', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(95)<2000'],
    http_req_failed: ['rate<0.05'],
  },
};

const TOKEN = __ENV.AUTH_TOKEN;

export default function () {
  const payload = JSON.stringify({
    prompt: 'Write a short poem about technology',
    modelId: 'doubao-text-v1',
    maxTokens: 100,
  });

  const params = {
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${TOKEN}`,
    },
  };

  const res = http.post(
    'http://localhost:8080/api/v1/creation/text/generate',
    payload,
    params
  );

  check(res, {
    'status is 200': (r) => r.status === 200,
  });

  sleep(2);
}
```

**执行**:
```bash
export AUTH_TOKEN="your_test_token"
k6 run text-generation-test.js
```

**预期结果**:
- P95响应时间 < 2000ms（受模型响应影响）
- 错误率 < 5%
- 并发200用户稳定运行

---

### 场景3：任务提交压测

**目标**: 验证任务队列的处理能力

**k6脚本**:
```javascript
// task-submit-test.js
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '1m', target: 100 },
    { duration: '5m', target: 300 },
    { duration: '1m', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(95)<500'],
    http_req_failed: ['rate<0.01'],
  },
};

const TOKEN = __ENV.AUTH_TOKEN;

export default function () {
  const payload = JSON.stringify({
    prompt: 'A beautiful landscape',
    modelId: 'doubao-image-v1',
    width: 512,
    height: 512,
  });

  const params = {
    headers: {
      'Content-Type': 'application/json',
      'Authorization': `Bearer ${TOKEN}`,
    },
  };

  const res = http.post(
    'http://localhost:8080/api/v1/creation/image',
    payload,
    params
  );

  check(res, {
    'status is 200': (r) => r.status === 200,
    'has taskId': (r) => JSON.parse(r.body).data.taskId !== undefined,
  });

  sleep(1);
}
```

**预期结果**:
- P95响应时间 < 500ms（仅任务提交）
- 错误率 < 1%
- 任务队列不积压

---

### 场景4：混合场景压测

**目标**: 模拟真实用户行为的混合负载

**k6脚本**:
```javascript
// mixed-load-test.js
import http from 'k6/http';
import { check, sleep, group } from 'k6';

export const options = {
  scenarios: {
    login: {
      executor: 'constant-vus',
      vus: 50,
      duration: '10m',
      exec: 'loginScenario',
    },
    browse: {
      executor: 'constant-vus',
      vus: 200,
      duration: '10m',
      exec: 'browseScenario',
    },
    create: {
      executor: 'constant-vus',
      vus: 100,
      duration: '10m',
      exec: 'createScenario',
    },
  },
};

export function loginScenario() {
  // 登录场景
  group('login', function () {
    const res = http.post('http://localhost:8080/api/v1/user/login', 
      JSON.stringify({ username: `user_${__VU}`, password: 'Test123456' }),
      { headers: { 'Content-Type': 'application/json' } }
    );
    check(res, { 'login success': (r) => r.status === 200 });
  });
  sleep(5);
}

export function browseScenario() {
  // 浏览场景
  group('browse', function () {
    http.get('http://localhost:8080/api/v1/works?page=1&size=20',
      { headers: { 'Authorization': `Bearer ${__ENV.AUTH_TOKEN}` } }
    );
  });
  sleep(2);
}

export function createScenario() {
  // 创作场景
  group('create', function () {
    const res = http.post('http://localhost:8080/api/v1/creation/text/generate',
      JSON.stringify({ prompt: 'Hello', modelId: 'doubao-text-v1' }),
      { headers: { 
        'Content-Type': 'application/json',
        'Authorization': `Bearer ${__ENV.AUTH_TOKEN}` 
      }}
    );
    check(res, { 'create success': (r) => r.status === 200 });
  });
  sleep(3);
}
```

**预期结果**:
- 系统在混合负载下稳定运行
- 各场景响应时间符合预期
- 无内存泄漏或资源耗尽

---

## 压力测试

### 极限压力测试

```bash
# 使用wrk进行极限压力测试
wrk -t12 -c400 -d60s http://localhost:8080/api/v1/health

# 参数说明:
# -t12: 12个线程
# -c400: 400个并发连接
# -d60s: 持续60秒
```

### 稳定性测试

```bash
# 长时间稳定性测试（24小时）
k6 run --duration 24h --vus 100 stability-test.js
```

---

## 性能分析

### 1. 收集性能数据

```bash
# 导出k6测试结果
k6 run --out json=results.json load-test.js

# 导出JMeter结果
jmeter -n -t test.jmx -l results.jtl
```

### 2. 分析瓶颈

**检查项**:
- CPU使用率 > 80%
- 内存使用率 > 85%
- 数据库连接池耗尽
- Redis连接数过高
- MQ队列积压

**工具**:
```bash
# JVM分析
jstat -gc <pid> 1000

# 线程分析
jstack <pid> > thread-dump.txt

# 内存分析
jmap -heap <pid>
```

### 3. 优化建议

| 瓶颈类型 | 优化方案 |
|----------|----------|
| CPU高 | 优化算法、增加实例 |
| 内存高 | 调整JVM参数、检查内存泄漏 |
| 数据库慢 | 添加索引、优化SQL、读写分离 |
| Redis慢 | 使用集群、优化数据结构 |
| MQ积压 | 增加消费者、优化处理逻辑 |

---

## 测试报告

测试完成后生成报告：

```bash
# 生成HTML报告
k6 run --out html=report.html load-test.js

# 查看报告
open report.html
```

---

## 下一步

性能测试通过后，请查看：
- [构建测试总结](build-and-test-summary.md)
