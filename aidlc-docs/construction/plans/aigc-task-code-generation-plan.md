# U5: aigc-task 代码生成计划

**单元**: aigc-task（任务调度服务）  
**日期**: 2026-04-27  
**关联故事**: US-005、US-006、US-007、US-008、US-012  
**依赖**: U1(aigc-base)、U2(aigc-common-tools)、U4(aigc-model)

---

## 代码位置
- **应用代码**: `aigc-platform/aigc-task/src/main/java/com/aigc/task/`
- **配置文件**: `aigc-platform/aigc-task/src/main/resources/`
- **测试代码**: `aigc-platform/aigc-task/src/test/java/com/aigc/task/`
- **文档**: `aidlc-docs/construction/aigc-task/code/`

---

## 执行步骤

- [x] Step 1: 创建 aigc-task 模块 POM
- [x] Step 2: 创建主启动类（AigcTaskApplication.java）
- [x] Step 3: 创建任务相关枚举和 DTO（TaskType、TaskStatusEvent、CreateTaskRequest、TaskStatusResponse）
- [x] Step 4: 创建任务实体（TaskImage、TaskVideo、TaskAudio）+ Mapper
- [x] Step 5: 创建 TaskService（任务 CRUD + 状态机）
- [x] Step 6: 创建 TaskSseService（Sinks.Many SSE 推送）
- [x] Step 7: 创建 RabbitMQ 配置（Exchange、Queue、DLQ 声明）
- [x] Step 8: 创建 TaskPublisher（任务入队）
- [x] Step 9: 创建 ImageTaskWorker（图像任务 Worker）
- [x] Step 10: 创建 VideoTaskWorker（视频任务 Worker）
- [x] Step 11: 创建 AudioTaskWorker（音频任务 Worker）
- [x] Step 12: 创建 TaskErrorRecorder（双语错误记录）
- [x] Step 13: 创建 ModelGatewayClient（调用 aigc-model 的 WebClient 封装）
- [x] Step 14: 创建 TaskController（对外 REST API）
- [x] Step 15: 创建 application.yml + bootstrap.yml
- [x] Step 16: 创建 MySQL Schema（task_image、task_video、task_audio）
- [x] Step 17: 创建单元测试（TaskServiceTest、TaskSseServiceTest）
- [x] Step 18: 生成代码摘要文档（code-summary.md）
