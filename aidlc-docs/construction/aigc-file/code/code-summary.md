# U6: aigc-file 代码生成摘要

**版本**: 1.1 | **日期**: 2026-04-27 | **状态**: 完成

---

## 模块概述

aigc-file 是文件存储服务，负责与火山云 TOS（对象存储）集成，提供文件上传、下载、预签名URL生成等功能。

---

## 生成文件清单

### 项目结构
| 文件 | 说明 |
|------|------|
| `aigc-file/pom.xml` | 模块 POM（Spring MVC、TOS SDK、MySQL、Nacos） |
| `AigcFileApplication.java` | 主启动类 |

### 领域模型
| 文件 | 说明 |
|------|------|
| `domain/FileMetadata.java` | 文件元数据实体（含taskId关联、访问类型） |
| `mapper/FileMetadataMapper.java` | MyBatis-Plus Mapper |

### 配置
| 文件 | 说明 |
|------|------|
| `config/TosProperties.java` | TOS 配置属性（含 CDN 支持、预签名有效期） |

### TOS 集成
| 文件 | 说明 |
|------|------|
| `tos/TosClientWrapper.java` | TOS SDK 封装（上传/预签名/删除/检查存在） |

### 服务层
| 文件 | 说明 |
|------|------|
| `service/FileStorageService.java` | 文件存储服务（规范化 Key + 元数据管理） |

### Controller
| 文件 | 说明 |
|------|------|
| `controller/FileController.java` | REST API（上传/预签名URL/列表/删除） |

### 配置文件
| 文件 | 说明 |
|------|------|
| `resources/application.yml` | 完整配置（TOS、MySQL、Nacos） |
| `resources/bootstrap.yml` | Nacos 引导配置 |
| `resources/db/migration/V1__create_file_tables.sql` | file_metadata 建表脚本 |

### 测试
| 文件 | 说明 |
|------|------|
| `FileStorageServiceTest.java` | 单元测试（4个用例） |

---

## API 接口

### 外部接口（/api/v1/file）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /upload | 上传文件 |
| GET | /presigned-url/{fileKey} | 获取预签名URL |
| GET | /list | 按taskId查询文件列表 |
| DELETE | /{fileKey} | 删除文件 |

### 内部接口（/internal/file）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | /upload-bytes | 字节数组上传（供Worker调用） |
| GET | /metadata/{fileKey} | 获取文件元数据 |

---

## 关键设计决策

1. **规范化 Key 结构**：`{prefix}{date}/{taskId}/{uuid}.{ext}`，按日期分目录，便于管理和清理
2. **TOS 异常统一转换**：TosClientException/TosServerException 统一转为 FileException，上层无需感知 SDK 细节
3. **CDN 可选**：通过 `cdnEnabled` 配置开关，生产环境可启用 CDN 加速，开发环境直连 TOS
4. **公开/私有文件分离**：PUBLIC 文件生成永久 URL 存入元数据，PRIVATE 文件每次按需生成预签名 URL
5. **字节数组上传接口**：专为 aigc-task Worker 提供，避免 Worker 直接依赖 TOS SDK

---

## 数据库表结构

### file_metadata

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| file_key | VARCHAR(255) | TOS对象Key |
| original_name | VARCHAR(255) | 原始文件名 |
| content_type | VARCHAR(100) | MIME类型 |
| file_size | BIGINT | 文件大小(字节) |
| task_id | VARCHAR(64) | 关联任务ID |
| user_id | BIGINT | 上传用户ID |
| tenant_id | BIGINT | 租户ID |
| access_type | VARCHAR(20) | PUBLIC/PRIVATE |
| permanent_url | VARCHAR(500) | 永久URL(PUBLIC文件) |
| create_time | DATETIME | 创建时间 |

---

## 关联用户故事

- **US-005**: 图像创作（生成结果存储）
- **US-007**: 视频创作（生成结果存储）
- **US-008**: 音频创作（TTS结果存储）
- **US-009**: 作品库管理（作品文件存储）
