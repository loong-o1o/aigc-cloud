package com.aigc.model.adapter;

import com.aigc.base.exception.ModelException;
import com.aigc.model.adapter.impl.AliyunAdapter;
import com.aigc.model.adapter.impl.OpenAIAdapter;
import com.aigc.model.adapter.impl.PrivateModelAdapter;
import com.aigc.model.adapter.impl.VolcEngineAdapter;
import com.aigc.model.error.ModelErrorTranslator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * ModelAdapterFactory 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("ModelAdapterFactory - 适配器工厂测试")
class ModelAdapterFactoryTest {

    @Mock
    private WebClient.Builder webClientBuilder;

    @Mock
    private ModelErrorTranslator errorTranslator;

    private ModelAdapterFactory factory;

    @BeforeEach
    void setUp() {
        List<ModelAdapter> adapters = List.of(
                new VolcEngineAdapter(webClientBuilder, errorTranslator),
                new AliyunAdapter(webClientBuilder, errorTranslator),
                new OpenAIAdapter(webClientBuilder, errorTranslator),
                new PrivateModelAdapter(webClientBuilder, errorTranslator)
        );
        factory = new ModelAdapterFactory(adapters);
    }

    @Test
    @DisplayName("应能获取火山引擎适配器")
    void shouldGetVolcEngineAdapter() {
        ModelAdapter adapter = factory.getAdapter("volcengine");
        assertThat(adapter).isInstanceOf(VolcEngineAdapter.class);
        assertThat(adapter.getProvider()).isEqualTo("volcengine");
    }

    @Test
    @DisplayName("应能获取阿里云适配器")
    void shouldGetAliyunAdapter() {
        ModelAdapter adapter = factory.getAdapter("aliyun");
        assertThat(adapter).isInstanceOf(AliyunAdapter.class);
    }

    @Test
    @DisplayName("应能获取 OpenAI 适配器")
    void shouldGetOpenAIAdapter() {
        ModelAdapter adapter = factory.getAdapter("openai");
        assertThat(adapter).isInstanceOf(OpenAIAdapter.class);
    }

    @Test
    @DisplayName("应能获取私有模型适配器")
    void shouldGetPrivateModelAdapter() {
        ModelAdapter adapter = factory.getAdapter("private");
        assertThat(adapter).isInstanceOf(PrivateModelAdapter.class);
    }

    @Test
    @DisplayName("未知厂商应抛出 ModelException")
    void shouldThrowModelExceptionForUnknownProvider() {
        assertThatThrownBy(() -> factory.getAdapter("unknown-provider"))
                .isInstanceOf(ModelException.class)
                .hasMessageContaining("unknown-provider");
    }

    @Test
    @DisplayName("应能获取所有已注册厂商")
    void shouldGetAllRegisteredProviders() {
        assertThat(factory.getRegisteredProviders())
                .containsExactlyInAnyOrder("volcengine", "aliyun", "openai", "private");
    }

    @Test
    @DisplayName("手动注册适配器后应能获取")
    void shouldGetManuallyRegisteredAdapter() {
        ModelAdapter mockAdapter = new VolcEngineAdapter(webClientBuilder, errorTranslator) {
            @Override
            public String getProvider() {
                return "custom-provider";
            }
        };
        factory.registerAdapter("custom-provider", mockAdapter);

        ModelAdapter retrieved = factory.getAdapter("custom-provider");
        assertThat(retrieved.getProvider()).isEqualTo("custom-provider");
    }
}
