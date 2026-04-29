package com.aigc.gateway.handler;

import com.aigc.base.enums.ErrorCode;
import com.aigc.base.result.Result;
import com.aigc.gateway.util.ResponseUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 网关全局异常处理器
 *
 * <p>捕获网关层未被过滤器处理的异常，统一返回 {@link Result} 格式的错误响应。
 *
 * <p>优先级 -1，高于 Spring Boot 默认的 {@code DefaultErrorWebExceptionHandler}（优先级 -2147483648）。
 *
 * <p>处理场景：
 * <ul>
 *   <li>下游服务不可用（503 Service Unavailable）</li>
 *   <li>路由未找到（404 Not Found）</li>
 *   <li>连接超时（504 Gateway Timeout）</li>
 *   <li>其他未预期异常（500 Internal Server Error）</li>
 * </ul>
 */
@Slf4j
@Order(-1)
@Component
public class GatewayExceptionHandler implements ErrorWebExceptionHandler {

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        String path = exchange.getRequest().getPath().value();
        log.error("[GatewayExceptionHandler] Unhandled exception. path={}, error={}", path, ex.getMessage());

        if (ex instanceof NotFoundException) {
            // 下游服务实例未找到（Nacos 中无可用实例）
            log.warn("[GatewayExceptionHandler] No available service instance. path={}", path);
            return ResponseUtils.writeErrorResponse(
                    exchange,
                    HttpStatus.SERVICE_UNAVAILABLE,
                    Result.fail(ErrorCode.SYSTEM_ERROR)
            );
        }

        if (ex instanceof ResponseStatusException rse) {
            HttpStatus status = HttpStatus.resolve(rse.getStatusCode().value());
            if (status == null) {
                status = HttpStatus.INTERNAL_SERVER_ERROR;
            }

            return switch (status) {
                case NOT_FOUND -> ResponseUtils.writeErrorResponse(
                        exchange,
                        HttpStatus.NOT_FOUND,
                        Result.fail(ErrorCode.NOT_FOUND)
                );
                case SERVICE_UNAVAILABLE -> ResponseUtils.writeErrorResponse(
                        exchange,
                        HttpStatus.SERVICE_UNAVAILABLE,
                        Result.fail(ErrorCode.SYSTEM_ERROR)
                );
                case GATEWAY_TIMEOUT -> ResponseUtils.writeErrorResponse(
                        exchange,
                        HttpStatus.GATEWAY_TIMEOUT,
                        Result.fail(ErrorCode.MODEL_TIMEOUT)
                );
                default -> ResponseUtils.writeErrorResponse(
                        exchange,
                        HttpStatus.INTERNAL_SERVER_ERROR,
                        Result.fail(ErrorCode.SYSTEM_ERROR)
                );
            };
        }

        // 其他未预期异常
        return ResponseUtils.writeErrorResponse(
                exchange,
                HttpStatus.INTERNAL_SERVER_ERROR,
                Result.fail(ErrorCode.SYSTEM_ERROR)
        );
    }
}
