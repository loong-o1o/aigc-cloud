package com.aigc.base.handler;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.exception.BizException;
import com.aigc.base.result.Result;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.support.WebExchangeBindException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebExceptionHandler;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

/**
 * WebFlux 全局异常处理器
 * <p>
 * 适用于：aigc-business、aigc-model、aigc-task（WebFlux服务）
 */
@Slf4j
@Order(-1)
@Component
@RequiredArgsConstructor
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.REACTIVE)
public class GlobalReactiveExceptionHandler implements WebExceptionHandler {

    private final ObjectMapper objectMapper;

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        Result<?> result;
        HttpStatus httpStatus = HttpStatus.OK;

        if (ex instanceof BizException bizEx) {
            log.warn("业务异常 [{}]: {}", bizEx.getCode(), bizEx.getMessage());
            result = Result.fail(bizEx.getCode(), bizEx.getMessage());

        } else if (ex instanceof WebExchangeBindException bindEx) {
            String errorMsg = bindEx.getBindingResult().getFieldErrors().stream()
                    .map(FieldError::getDefaultMessage)
                    .collect(Collectors.joining("; "));
            log.warn("参数校验失败: {}", errorMsg);
            result = Result.fail(ErrorCode.PARAM_ERROR, errorMsg);

        } else if (ex instanceof TimeoutException) {
            log.warn("请求超时: {}", ex.getMessage());
            result = Result.fail(ErrorCode.MODEL_TIMEOUT);

        } else if (ex instanceof ResponseStatusException rse) {
            httpStatus = HttpStatus.valueOf(rse.getStatusCode().value());
            result = Result.fail(httpStatus.value(), rse.getReason() != null ? rse.getReason() : httpStatus.getReasonPhrase());

        } else {
            log.error("系统异常", ex);
            result = Result.fail(ErrorCode.SYSTEM_ERROR);
        }

        return writeResponse(exchange, result, httpStatus);
    }

    private Mono<Void> writeResponse(ServerWebExchange exchange, Result<?> result, HttpStatus status) {
        exchange.getResponse().setStatusCode(status);
        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);

        byte[] bytes;
        try {
            bytes = objectMapper.writeValueAsBytes(result);
        } catch (JsonProcessingException e) {
            bytes = "{\"code\":1999,\"message\":\"系统内部错误\"}".getBytes(StandardCharsets.UTF_8);
        }

        DataBuffer buffer = exchange.getResponse().bufferFactory().wrap(bytes);
        return exchange.getResponse().writeWith(Mono.just(buffer));
    }
}
