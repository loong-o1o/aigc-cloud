# U6: aigc-file 代码生成计划

**单元**: aigc-file（文件存储服务）  
**日期**: 2026-04-27  
**关联故事**: US-005、US-007、US-008、US-009  
**依赖**: U1(aigc-base)、U2(aigc-common-tools)

---

## 代码位置
- **应用代码**: `aigc-platform/aigc-file/src/main/java/com/aigc/file/`
- **配置文件**: `aigc-platform/aigc-file/src/main/resources/`
- **测试代码**: `aigc-platform/aigc-file/src/test/java/com/aigc/file/`
- **文档**: `aidlc-docs/construction/aigc-file/code/`

---

## 执行步骤

- [x] Step 1: 创建 aigc-file 模块 POM
- [x] Step 2: 创建主启动类（AigcFileApplication.java）
- [x] Step 3: 创建 FileMetadata 实体 + FileMetadataMapper
- [x] Step 4: 创建 TosProperties 配置属性类
- [x] Step 5: 创建 TosClientWrapper（火山云 TOS SDK 封装）
- [x] Step 6: 创建 FileStorageService（上传/下载/删除/查询）
- [x] Step 7: 创建 FileController（对外 REST API）
- [x] Step 8: 创建 application.yml + bootstrap.yml
- [x] Step 9: 创建 MySQL Schema（file_metadata）
- [x] Step 10: 创建单元测试（FileStorageServiceTest）
- [x] Step 11: 生成代码摘要文档（code-summary.md）
