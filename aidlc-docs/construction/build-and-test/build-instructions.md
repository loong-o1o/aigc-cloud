# AIGC创作平台 - 构建指南

**版本**: 1.0 | **日期**: 2026-04-27

---

## 前置条件

### 构建工具
- **JDK**: 17+ (推荐 OpenJDK 17 或 Amazon Corretto 17)
- **Maven**: 3.8.0+
- **Git**: 2.30+

### 环境依赖
- **MySQL**: 8.0+
- **Redis**: 6.0+
- **RabbitMQ**: 3.12+
- **MongoDB**: 6.0+
- **Nacos**: 2.3.0+
- **XXL-JOB Admin**: 2.4.1+

### 系统要求
- **操作系统**: Linux/macOS/Windows
- **内存**: 最低 8GB，推荐 16GB
- **磁盘**: 至少 10GB 可用空间

---

## 构建步骤

### 1. 克隆代码仓库

```bash
git clone <repository-url>
cd aigc-platform
```

### 2. 配置环境变量

创建 `.env` 文件或设置环境变量：

```bash
# Nacos配置
export NACOS_SERVER_ADDR=localhost:8848
export NACOS_NAMESPACE=
export NACOS_GROUP=DEFAULT_GROUP

# MySQL配置
export MYSQL_HOST=localhost
export MYSQL_PORT=3306
export MYSQL_DATABASE=aigc_platform
export MYSQL_USERNAME=root
export MYSQL_PASSWORD=your_password

# Redis配置
export REDIS_HOST=localhost
export REDIS_PORT=6379
export REDIS_PASSWORD=

# RabbitMQ配置
export RABBITMQ_HOST=localhost
export RABBITMQ_PORT=5672
export RABBITMQ_USERNAME=guest
export RABBITMQ_PASSWORD=guest

# MongoDB配置
export MONGODB_URI=mongodb://localhost:27017/aigc_platform

# XXL-JOB配置
export XXL_JOB_ADMIN_ADDRESSES=http://localhost:8080/xxl-job-admin
export XXL_JOB_ACCESS_TOKEN=default_token

# 火山云TOS配置
export TOS_ACCESS_KEY=your_access_key
export TOS_SECRET_KEY=your_secret_key
export TOS_ENDPOINT=tos-cn-beijing.volces.com
export TOS_BUCKET=aigc-files
```

### 3. 安装依赖

```bash
# 下载所有Maven依赖
mvn dependency:resolve -U

# 验证依赖树
mvn dependency:tree
```

### 4. 编译所有模块

```bash
# 清理并编译（跳过测试）
mvn clean compile -DskipTests

# 或完整构建（包含测试）
mvn clean install
```

### 5. 打包所有服务

```bash
# 打包所有模块
mvn clean package -DskipTests

# 打包后的JAR文件位置
# aigc-gateway/target/aigc-gateway-1.0.0-SNAPSHOT.jar
# aigc-model/target/aigc-model-1.0.0-SNAPSHOT.jar
# aigc-task/target/aigc-task-1.0.0-SNAPSHOT.jar
# aigc-file/target/aigc-file-1.0.0-SNAPSHOT.jar
# aigc-billing/target/aigc-billing-1.0.0-SNAPSHOT.jar
# aigc-business/target/aigc-business-1.0.0-SNAPSHOT.jar
# aigc-admin/target/aigc-admin-1.0.0-SNAPSHOT.jar
# aigc-scheduler/target/aigc-scheduler-1.0.0-SNAPSHOT.jar
```

### 6. 验证构建成功

**预期输出**:
```
[INFO] Reactor Summary:
[INFO] 
[INFO] AIGC Platform - Parent ............................ SUCCESS
[INFO] AIGC Platform - Base .............................. SUCCESS
[INFO] AIGC Platform - Common Tools ...................... SUCCESS
[INFO] AIGC Platform - Gateway ........................... SUCCESS
[INFO] AIGC Platform - Model Service ..................... SUCCESS
[INFO] AIGC Platform - Task Service ...................... SUCCESS
[INFO] AIGC Platform - File Service ...................... SUCCESS
[INFO] AIGC Platform - Billing Service ................... SUCCESS
[INFO] AIGC Platform - Business Service .................. SUCCESS
[INFO] AIGC Platform - Admin Service ..................... SUCCESS
[INFO] AIGC Platform - Scheduler Service ................. SUCCESS
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
```

**构建产物**:

| 模块 | JAR文件 | 大小(约) |
|------|---------|----------|
| aigc-base | aigc-base-1.0.0-SNAPSHOT.jar | 50KB |
| aigc-common-tools | aigc-common-tools-1.0.0-SNAPSHOT.jar | 80KB |
| aigc-gateway | aigc-gateway-1.0.0-SNAPSHOT.jar | 30MB |
| aigc-model | aigc-model-1.0.0-SNAPSHOT.jar | 35MB |
| aigc-task | aigc-task-1.0.0-SNAPSHOT.jar | 32MB |
| aigc-file | aigc-file-1.0.0-SNAPSHOT.jar | 28MB |
| aigc-billing | aigc-billing-1.0.0-SNAPSHOT.jar | 30MB |
| aigc-business | aigc-business-1.0.0-SNAPSHOT.jar | 35MB |
| aigc-admin | aigc-admin-1.0.0-SNAPSHOT.jar | 32MB |
| aigc-scheduler | aigc-scheduler-1.0.0-SNAPSHOT.jar | 28MB |

---

## 单模块构建

如需单独构建某个模块：

```bash
# 构建单个模块（需先构建依赖模块）
mvn clean install -pl aigc-base,aigc-common-tools
mvn clean package -pl aigc-gateway -am

# -pl: 指定模块
# -am: 同时构建依赖模块
```

---

## 故障排除

### 依赖下载失败

**原因**: Maven仓库连接问题或依赖版本不存在

**解决方案**:
```bash
# 1. 检查网络连接
ping repo1.maven.org

# 2. 清理本地仓库缓存
rm -rf ~/.m2/repository/com/aigc

# 3. 强制更新依赖
mvn clean install -U

# 4. 如使用私有仓库，检查settings.xml配置
cat ~/.m2/settings.xml
```

### 编译错误

**原因**: JDK版本不匹配或代码语法错误

**解决方案**:
```bash
# 1. 检查JDK版本
java -version
# 确保输出显示 17.x.x

# 2. 设置JAVA_HOME
export JAVA_HOME=/path/to/jdk17

# 3. 检查编译错误详情
mvn clean compile -X
```

### 内存不足

**原因**: Maven构建需要较多内存

**解决方案**:
```bash
# 增加Maven内存
export MAVEN_OPTS="-Xmx2g -XX:MaxMetaspaceSize=512m"

# 或在.mvn/jvm.config中配置
echo "-Xmx2g" > .mvn/jvm.config
```

### Lombok注解处理器问题

**原因**: IDE未正确配置Lombok

**解决方案**:
```bash
# 1. 确保pom.xml中有lombok依赖
# 2. IDE安装Lombok插件
# 3. 启用注解处理器
# IntelliJ: Settings → Build → Compiler → Annotation Processors → Enable
```

---

## Docker构建（可选）

如需构建Docker镜像：

```bash
# 构建所有服务镜像
for service in gateway model task file billing business admin scheduler; do
  docker build -t aigc-$service:1.0.0 -f aigc-$service/Dockerfile aigc-$service/
done

# 或使用docker-compose
docker-compose build
```

---

## 下一步

构建成功后，请参考以下文档：
- [单元测试指南](unit-test-instructions.md)
- [集成测试指南](integration-test-instructions.md)
- [性能测试指南](performance-test-instructions.md)
