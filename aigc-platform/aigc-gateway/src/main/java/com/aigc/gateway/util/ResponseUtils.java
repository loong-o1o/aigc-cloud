package com.aigc.gateway.util;

import com.aigc.base.result.Result;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;

/**
 * 网关响应工具类
 *
 * <p>提供统一的错误响应写入方法，确保网关层错误响应格式与下游服务一致（{@link Result}）。
 */
@Slf4j
public final class ResponseUtils {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private ResponseUtils() {
        // 工具类，禁止实例化
    }

    /**
     * 向客户端写入 JSON 格式的错误响应
     *
     * @param exchange    当前请求上下文
     * @param httpStatus  HTTP 状态码
     * @param result      业务响应体
     * @return 写入完成的 Mono
     */
    public static Mono<Void> writeErrorResponse(
            ServerWebExchange exchange,
            HttpStatus httpStatus,
            Result<?> result) {

        exchange.getResponse().setStatusCode(httpStatus);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);

        byte[] bytes;
        try {
            bytes = OBJECT_MAPPER.writeValueAsBytes(result);
        } catch (JsonProcessingException e) {
            log.error("[ResponseUtils] Failed to serialize error response", e);
            bytes = "{\"code\":1999,\"message\":\"系统内部错误\"}".getBytes(StandardCharsets.UTF_8);
        }

        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }
}
