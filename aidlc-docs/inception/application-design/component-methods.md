# AIGC创作平台 - 组件方法签名

**版本**: 1.0 | **日期**: 2026-04-24  
> 注：此处定义高层方法签名与职责，详细业务规则在 Construction 阶段的 Functional Design 中定义。

---

## C1：aigc-gateway

### GatewayAuthFilter（JWT认证过滤器）
```java
// 全局过滤器，拦截所有请求进行JWT校验
public class GatewayAuthFilter implements GlobalFilter, Ordered {
    Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain);
    // 从 Authorization Header 提取并验证 JWT Token
    // 将 userId、tenantId 注入下游请求 Header
    // 白名单路径（登录/注册）直接放行
}
```

### RateLimitFilter（限流过滤器）
```java
public class RateLimitFilter implements GlobalFilter {
    Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain);
    // 基于 Redis + Sentinel 实现全局 QPS 限流
    // 超限返回 429 Too Many Requests
}
```

---

## C2：aigc-business（业务服务）

### TextCreationController
```java
@RestController
@RequestMapping("/api/v1/creation/text")
public class TextCreationController {
    // 文本生成（流式SSE）
    Flux<ServerSentEvent<String>> generateText(
        @RequestBody TextGenerationRequest request,
        @AuthenticationPrincipal UserContext user
    );

    // 多轮对话
    Flux<ServerSentEvent<String>> chat(
        @RequestBody ChatRequest request,
        @AuthenticationPrincipal UserContext user
    );
}
```

### ImageCreationController
```java
@RestController
@RequestMapping("/api/v1/creation/image")
public class ImageCreationController {
    // 提交图像生成任务，返回taskId
    Mono<Result<TaskSubmitResponse>> submitImageTask(
        @RequestBody ImageGenerationRequest request,
        @AuthenticationPrincipal UserContext user
    );

    // SSE订阅任务状态
    Flux<ServerSentEvent<TaskStatusEvent>> subscribeTaskStatus(
        @PathVariable String taskId,
        @AuthenticationPrincipal UserContext user
    );
}
```

### VideoCreationController
```java
@RestController
@RequestMapping("/api/v1/creation/video")
public class VideoCreationController {
    Mono<Result<TaskSubmitResponse>> submitVideoTask(
        @RequestBody VideoGenerationRequest request,
        @AuthenticationPrincipal UserContext user
    );

    Flux<ServerSentEvent<TaskStatusEvent>> subscribeTaskStatus(
        @PathVariable String taskId,
        @AuthenticationPrincipal UserContext user
    );

    Mono<Result<Void>> cancelTask(
        @PathVariable String taskId,
        @AuthenticationPrincipal UserContext user
    );
}
```

### AudioCreationController
```java
@RestController
@RequestMapping("/api/v1/creation/audio")
public class AudioCreationController {
    Mono<Result<TaskSubmitResponse>> submitTtsTask(
        @RequestBody TtsRequest request,
        @AuthenticationPrincipal UserContext user
    );
}
```

### UserController
```java
@RestController
@RequestMapping("/api/v1/user")
public class UserController {
    Mono<Result<Void>> register(@RequestBody RegisterRequest request);
    Mono<Result<LoginResponse>> login(@RequestBody LoginRequest request);
    Mono<Result<UserProfileResponse>> getProfile(@AuthenticationPrincipal UserContext user);
    Mono<Result<QuotaResponse>> getQuota(@AuthenticationPrincipal UserContext user);
}
```

### WorksController
```java
@RestController
@RequestMapping("/api/v1/works")
public class WorksController {
    Mono<Result<PageResult<WorksVO>>> listWorks(WorksQueryRequest request, @AuthenticationPrincipal UserContext user);
    Mono<Result<String>> shareWork(@PathVariable Long workId, @AuthenticationPrincipal UserContext user);
    Mono<Result<Void>> deleteWork(@PathVariable Long workId, @AuthenticationPrincipal UserContext user);
    Mono<Result<Void>> tagWork(@PathVariable Long workId, @RequestBody TagRequest request);
}
```

---

## C3：aigc-model（模型管理服务）

### ModelGatewayService（核心统一调用接口）
```java
public interface ModelGatewayService {
    // 文本生成（流式）
    Flux<String> generateTextStream(UnifiedTextRequest request);

    // 文本生成（非流式）
    Mono<UnifiedTextResponse> generateText(UnifiedTextRequest request);

    // 图像生成（异步，返回第三方任务ID）
    Mono<String> submitImageTask(UnifiedImageRequest request);

    // 视频生成（异步，返回第三方任务ID）
    Mono<String> submitVideoTask(UnifiedVideoRequest request);

    // 音频生成（TTS）
    Mono<byte[]> generateAudio(UnifiedAudioRequest request);

    // 向量化
    Mono<float[]> embed(UnifiedEmbedRequest request);

    // 查询第三方任务状态
    Mono<ThirdPartyTaskStatus> queryTaskStatus(String provider, String thirdPartyTaskId);
}
```

### ModelAdapterFactory（适配器工厂）
```java
public class ModelAdapterFactory {
    // 根据模型提供商获取对应适配器
    ModelAdapter getAdapter(String provider);
    void registerAdapter(String provider, ModelAdapter adapter);
}
```

### ModelAdapter（适配器接口，各厂商实现）
```java
public interface ModelAdapter {
    // 将统一请求参数转换为厂商特定参数
    Object convertRequest(UnifiedRequest request, ModelConfig config);
    // 将厂商响应转换为统一响应
    UnifiedResponse convertResponse(Object vendorResponse);
    // 获取支持的模型类型
    Set<ModelType> supportedTypes();
}
// 实现类：VolcEngineAdapter、AliyunAdapter、OpenAIAdapter、PrivateModelAdapter
```

### ModelRouterService（路由服务）
```java
public class ModelRouterService {
    // 根据模型ID和当前状态选择最优实例
    Mono<ModelInstance> selectInstance(String modelId, ModelType type);
    // 更新模型实例健康状态
    void updateInstanceHealth(String instanceId, HealthStatus status);
}
```

### ModelConfigService（配置管理）
```java
public class ModelConfigService {
    Mono<ModelConfig> getModelConfig(String modelId);
    Mono<List<ModelConfig>> listModels(ModelType type);
    Mono<Void> saveModelConfig(ModelConfig config);
    Mono<Void> publishConfig(String modelId); // 推送至Nacos
}
```

### ModelCallLogService（调用日志）
```java
public class ModelCallLogService {
    // 记录调用日志至MongoDB
    Mono<Void> recordCallLog(ModelCallLog log);
    // 记录错误（含原始错误 + 中文优化）
    Mono<Void> recordError(ModelCallError error);
}
```

---

## C4：aigc-task（任务调度服务）

### TaskService（任务核心服务）
```java
public class TaskService {
    // 创建任务（生成全局唯一taskId，入队MQ）
    Mono<String> createTask(CreateTaskRequest request);
    // 查询任务状态（先查Redis，再查DB）
    Mono<TaskStatusResponse> getTaskStatus(String taskId);
    // 取消任务
    Mono<Void> cancelTask(String taskId, Long userId);
    // 更新任务状态（Worker调用）
    Mono<Void> updateTaskStatus(String taskId, TaskStatus status, TaskResult result);
}
```

### TaskSseService（SSE推送服务）
```java
public class TaskSseService {
    // 注册SSE连接，返回事件流
    Flux<ServerSentEvent<TaskStatusEvent>> subscribe(String taskId, Long userId);
    // 推送状态事件到指定taskId的所有订阅者
    void pushEvent(String taskId, TaskStatusEvent event);
    // 清理已完成任务的SSE连接
    void cleanup(String taskId);
}
```

### TaskWorker（MQ消费者）
```java
@RabbitListener
public class TaskWorker {
    // 消费图像生成任务
    void processImageTask(ImageTaskMessage message);
    // 消费视频生成任务
    void processVideoTask(VideoTaskMessage message);
    // 消费音频生成任务
    void processAudioTask(AudioTaskMessage message);
}
```

### TaskErrorRecorder（错误记录）
```java
public class TaskErrorRecorder {
    // 记录任务错误（写入对应业务模块表）
    void recordError(String taskId, TaskType type, String rawError, String friendlyError, String apiTaskId);
    // 查询任务错误（用户侧，返回中文友好提示）
    TaskErrorVO getErrorForUser(String taskId);
    // 查询任务错误（运维侧，返回原始错误）
    TaskErrorDetailVO getErrorForAdmin(String taskId);
}
```

---

## C5：aigc-billing（计费统计服务）

### BillingService（计费核心服务）
```java
public class BillingService {
    // 消费计费事件，记录用量
    void consumeBillingEvent(BillingEvent event);
    // 检查配额（调用前校验，返回是否允许）
    Mono<QuotaCheckResult> checkQuota(Long userId, Long tenantId, ModelType type, int estimatedUsage);
    // 查询用户账单
    PageResult<BillRecord> queryBills(BillQueryRequest request);
    // 查询用量明细
    List<UsageDetail> queryUsageDetail(Long userId, LocalDate start, LocalDate end);
}
```

### BillingStrategyFactory（计费策略工厂）
```java
public class BillingStrategyFactory {
    BillingStrategy getStrategy(ModelType type, BillingMode mode);
}

public interface BillingStrategy {
    // 计算本次调用费用
    BigDecimal calculate(BillingContext context);
    // 支持的计费模式
    BillingMode supportedMode();
}
// 实现：TokenBillingStrategy、CountBillingStrategy、ResourceBillingStrategy
```

### QuotaService（配额管理）
```java
public class QuotaService {
    // 分配子账户配额
    void allocateQuota(Long parentUserId, Long childUserId, QuotaAllocation allocation);
    // 获取当前配额状态
    QuotaStatus getQuotaStatus(Long userId, Long tenantId);
    // 重置周期配额（定时任务调用）
    void resetPeriodQuota(Long tenantId);
}
```

---

## C6：aigc-file（文件存储服务）

### FileStorageService
```java
public class FileStorageService {
    // 上传文件至TOS，返回文件元数据
    FileMetadata upload(InputStream inputStream, String fileName, String contentType, String taskId);
    // 生成预签名URL（默认有效期1小时）
    String generatePresignedUrl(String fileKey, Duration expiry);
    // 删除文件（TOS + 元数据）
    void delete(String fileKey);
    // 根据taskId查询关联文件列表
    List<FileMetadata> listByTaskId(String taskId);
}
```

### TosClientWrapper（TOS SDK封装）
```java
public class TosClientWrapper {
    void putObject(String bucket, String key, InputStream data, long contentLength, String contentType);
    String generatePresignedUrl(String bucket, String key, Duration expiry);
    void deleteObject(String bucket, String key);
}
```

---

## C7：aigc-admin（管理后台服务）

### AdminModelController
```java
@RestController
@RequestMapping("/admin/api/v1/model")
public class AdminModelController {
    Result<PageResult<ModelConfigVO>> listModels(ModelQueryRequest request);
    Result<Void> saveModel(@RequestBody ModelConfigDTO dto);
    Result<Void> publishModel(@PathVariable String modelId);
    Result<Void> offlineModel(@PathVariable String modelId);
    Result<Void> triggerCircuitBreaker(@PathVariable String modelId, CircuitBreakerAction action);
}
```

### AdminUserController
```java
@RestController
@RequestMapping("/admin/api/v1/user")
public class AdminUserController {
    Result<PageResult<UserVO>> listUsers(UserQueryRequest request);
    Result<Void> banUser(@PathVariable Long userId, @RequestBody BanRequest request);
    Result<Void> unbanUser(@PathVariable Long userId);
    Result<Void> adjustQuota(@PathVariable Long userId, @RequestBody QuotaAdjustRequest request);
}
```

### AdminTaskController
```java
@RestController
@RequestMapping("/admin/api/v1/task")
public class AdminTaskController {
    Result<PageResult<TaskDetailVO>> listTasks(TaskQueryRequest request);
    Result<TaskDetailVO> getTaskDetail(@PathVariable String taskId); // 含原始错误
    Result<Void> retryTask(@PathVariable String taskId);
}
```

---

## C8：aigc-scheduler（定时任务服务）

### BillingSettlementJob（计费结算任务）
```java
@XxlJob("dailyBillingSettlement")
public class BillingSettlementJob {
    ReturnT<String> dailySettlement(String param);  // 日结
    ReturnT<String> monthlySettlement(String param); // 月结
    ReturnT<String> resetPeriodQuota(String param);  // 配额重置
}
```

### TaskMaintenanceJob（任务维护）
```java
@XxlJob("taskMaintenance")
public class TaskMaintenanceJob {
    ReturnT<String> scanTimeoutTasks(String param);  // 超时任务扫描
    ReturnT<String> cleanZombieTasks(String param);  // 僵尸任务清理
    ReturnT<String> archiveHistoryData(String param); // 历史数据归档
}
```

### ModelHealthCheckJob（模型健康检查）
```java
@XxlJob("modelHealthCheck")
public class ModelHealthCheckJob {
    ReturnT<String> checkAllModels(String param);    // 全量健康检查
    ReturnT<String> probeCircuitBreaker(String param); // 熔断恢复探测
}
```

---

## C9：aigc-base（基础模块）

### Result（统一响应体）
```java
public class Result<T> {
    int code;
    String message;
    T data;
    String traceId;
    long timestamp;

    static <T> Result<T> success(T data);
    static <T> Result<T> fail(ErrorCode errorCode);
    static <T> Result<T> fail(int code, String message);
}
```

### BaseEntity / BaseTenantEntity
```java
public class BaseEntity {
    Long id;
    LocalDateTime createTime;
    LocalDateTime updateTime;
    Long createBy;
    Long updateBy;
    Integer deleted; // 逻辑删除：0正常 1删除
}

public class BaseTenantEntity extends BaseEntity {
    Long tenantId;
}
```

### TenantContext / UserContext
```java
public class TenantContext {
    static void set(Long tenantId);
    static Long get();
    static void clear();
}

public class UserContext {
    Long userId;
    Long tenantId;
    String username;
    List<String> roles;

    static void set(UserContext ctx);
    static UserContext get();
    static void clear();
}
```

### BizException（业务异常基类）
```java
public class BizException extends RuntimeException {
    int code;
    String message;

    BizException(ErrorCode errorCode);
    BizException(int code, String message);
}
// 子类：ModelException、TaskException、BillingException、FileException
```

---

## C10：aigc-common-tools（工具模块）

### SnowflakeIdGenerator
```java
public class SnowflakeIdGenerator {
    long nextId();
    String nextIdStr();
    String nextShortCode(); // 短码（Base62编码）
}
```

### CryptoUtils
```java
public class CryptoUtils {
    static String aesEncrypt(String plaintext, String key);
    static String aesDecrypt(String ciphertext, String key);
    static String rsaEncrypt(String plaintext, String publicKey);
    static String rsaDecrypt(String ciphertext, String privateKey);
    static String md5(String input);
    static String sha256(String input);
}
```

### JwtUtils
```java
public class JwtUtils {
    static String generateToken(Map<String, Object> claims, String secret, long expireSeconds);
    static Claims parseToken(String token, String secret);
    static boolean isExpired(String token, String secret);
}
```

### JsonUtils
```java
public class JsonUtils {
    static String toJson(Object obj);
    static <T> T fromJson(String json, Class<T> clazz);
    static <T> T fromJson(String json, TypeReference<T> typeRef);
    static Map<String, Object> toMap(Object obj);
}
```
