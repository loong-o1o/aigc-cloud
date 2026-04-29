package com.aigc.model.adapter;

import com.aigc.base.exception.ModelException;
import com.aigc.base.enums.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 模型适配器工厂
 *
 * <p>通过 Spring 自动注入所有 {@link ModelAdapter} 实现，
 * 按 provider 标识注册到内部 Map，运行时按需获取。
 *
 * <p>新增厂商只需：
 * <ol>
 *   <li>实现 {@link ModelAdapter} 接口</li>
 *   <li>添加 {@code @Component} 注解</li>
 *   <li>无需修改此工厂类</li>
 * </ol>
 */
@Slf4j
@Component
public class ModelAdapterFactory {

    /** provider → adapter 映射 */
    private final Map<String, ModelAdapter> adapterMap = new ConcurrentHashMap<>();

    /**
     * 通过构造器注入所有 ModelAdapter 实现（Spring 自动收集）
     */
    public ModelAdapterFactory(List<ModelAdapter> adapters) {
        adapters.forEach(adapter -> {
            adapterMap.put(adapter.getProvider(), adapter);
            log.info("[ModelAdapterFactory] Registered adapter: provider={}, type={}",
                    adapter.getProvider(), adapter.getClass().getSimpleName());
        });
    }

    /**
     * 根据厂商标识获取对应适配器
     *
     * @param provider 厂商标识（volcengine/aliyun/openai/private）
     * @return 对应的适配器实现
     * @throws ModelException 若未找到对应适配器
     */
    public ModelAdapter getAdapter(String provider) {
        ModelAdapter adapter = adapterMap.get(provider);
        if (adapter == null) {
            log.error("[ModelAdapterFactory] No adapter found for provider: {}", provider);
            throw new ModelException(ErrorCode.MODEL_UNAVAILABLE,
                    "不支持的模型厂商: " + provider, null);
        }
        return adapter;
    }

    /**
     * 手动注册适配器（用于测试或动态扩展）
     */
    public void registerAdapter(String provider, ModelAdapter adapter) {
        adapterMap.put(provider, adapter);
        log.info("[ModelAdapterFactory] Manually registered adapter: provider={}", provider);
    }

    /**
     * 获取所有已注册的厂商标识
     */
    public java.util.Set<String> getRegisteredProviders() {
        return adapterMap.keySet();
    }
}
