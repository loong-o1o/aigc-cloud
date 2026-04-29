# U2: aigc-common-tools 代码生成摘要

**日期**: 2026-04-24 | **状态**: 完成

---

## 生成文件清单

- `aigc-common-tools/pom.xml` — 模块POM（JJWT 0.12.5、OkHttp 4.12.0、Hutool）
- `id/SnowflakeIdGenerator.java` — 雪花算法ID生成器（线程安全、时钟回拨保护、Base62短码）
- `crypto/CryptoUtils.java` — 加解密工具（AES-GCM、RSA-OAEP、MD5、SHA256）
- `jwt/JwtUtils.java` — JWT工具（JJWT 0.12.x，HMAC-SHA256）
- `json/JsonUtils.java` — JSON工具（Jackson封装，支持泛型TypeReference）
- `datetime/DateTimeUtils.java` — 日期时间工具（Asia/Shanghai时区，月份边界计算）
- `file/FileTypeUtils.java` — 文件类型检测（魔数检测 + 扩展名映射，脱敏工具）
- `http/HttpClientUtils.java` — HTTP客户端（OkHttp连接池，同步请求封装）
- `validation/ValidationUtils.java` — 参数校验（手机号/邮箱/URL/用户名/密码，含脱敏）

### 测试
- `SnowflakeIdGeneratorTest.java` — 5个用例（含多线程并发唯一性测试）
- `CryptoUtilsTest.java` — 4个用例（AES加解密、哈希）
- `ValidationUtilsTest.java` — 4个用例
- `DateTimeUtilsTest.java` — 4个用例

---

## 关键设计决策

1. **AES-GCM 模式**：比 AES-CBC 更安全，内置认证标签，防篡改
2. **雪花算法时钟回拨保护**：5ms内等待追上，超过则抛异常
3. **JsonUtils 独立 ObjectMapper**：不依赖 Spring 容器，可在任意环境使用
4. **HttpClientUtils 仅同步**：异步场景统一使用 WebClient，避免混用
5. **文件类型双重检测**：扩展名 + 魔数，防止文件类型伪造攻击
