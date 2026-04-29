package com.aigc.tools.json;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Map;

/**
 * JSON 序列化/反序列化工具类
 * <p>
 * 内置独立的 ObjectMapper，不依赖 Spring 容器。
 * 如在 Spring 环境中使用，建议注入 Spring 管理的 ObjectMapper。
 */
@Slf4j
public final class JsonUtils {

    private static final ObjectMapper MAPPER;

    static {
        MAPPER = new ObjectMapper();
        MAPPER.registerModule(new JavaTimeModule());
        MAPPER.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        MAPPER.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
    }

    private JsonUtils() {}

    /**
     * 对象序列化为 JSON 字符串
     */
    public static String toJson(Object obj) {
        if (obj == null) return null;
        try {
            return MAPPER.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("JSON序列化失败: " + obj.getClass().getName(), e);
        }
    }

    /**
     * JSON 字符串反序列化为对象
     */
    public static <T> T fromJson(String json, Class<T> clazz) {
        if (json == null || json.isBlank()) return null;
        try {
            return MAPPER.readValue(json, clazz);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("JSON反序列化失败: " + clazz.getName(), e);
        }
    }

    /**
     * JSON 字符串反序列化（支持泛型，如 List<User>）
     * <p>
     * 使用示例：JsonUtils.fromJson(json, new TypeReference&lt;List&lt;User&gt;&gt;() {})
     */
    public static <T> T fromJson(String json, TypeReference<T> typeRef) {
        if (json == null || json.isBlank()) return null;
        try {
            return MAPPER.readValue(json, typeRef);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("JSON反序列化失败", e);
        }
    }

    /**
     * 对象转 Map
     */
    @SuppressWarnings("unchecked")
    public static Map<String, Object> toMap(Object obj) {
        return MAPPER.convertValue(obj, Map.class);
    }

    /**
     * JSON 字符串转 List
     */
    public static <T> List<T> toList(String json, Class<T> elementClass) {
        return fromJson(json, new TypeReference<>() {});
    }

    /**
     * 对象深拷贝（通过JSON序列化/反序列化实现）
     */
    public static <T> T deepCopy(Object obj, Class<T> clazz) {
        return fromJson(toJson(obj), clazz);
    }

    /**
     * 格式化输出（Pretty Print）
     */
    public static String toPrettyJson(Object obj) {
        if (obj == null) return null;
        try {
            return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("JSON格式化失败", e);
        }
    }
}
