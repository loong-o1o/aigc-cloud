package com.aigc.model.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * WebClient 连接池配置
 *
 * <p>为模型调用配置专用的 WebClient，包含：
 * <ul>
 *   <li>连接池（最大连接数、等待队列）</li>
 *   <li>连接超时、读写超时</li>
 *   <li>请求/响应日志（DEBUG 级别）</li>
 * </ul>
 */
@Slf4j
@Configuration
public class WebClientConfig {

    /**
     * 模型调用专用 WebClient.Builder
     *
     * <p>连接池配置：
     * <ul>
     *   <li>最大连接数：500（支持高并发模型调用）</li>
     *   <li>等待队列：1000</li>
     *   <li>连接最大空闲时间：30s</li>
     *   <li>连接最大存活时间：5min</li>
     * </ul>
     */
    @Bean
    public WebClient.Builder webClientBuilder() {
        // 连接池配置
        ConnectionProvider connectionProvider = ConnectionProvider.builder("model-connection-pool")
                .maxConnections(500)
                .maxIdleTime(Duration.ofSeconds(30))
                .maxLifeTime(Duration.ofMinutes(5))
                .pendingAcquireTimeout(Duration.ofSeconds(10))
                .pendingAcquireMaxCount(1000)
                .evictInBackground(Duration.ofSeconds(60))
                .build();

        // HTTP 客户端配置
        HttpClient httpClient = HttpClient.create(connectionProvider)
                // TCP 连接超时
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000)
                // 响应超时（全局默认，各适配器可覆盖）
                .responseTimeout(Duration.ofSeconds(60))
                .doOnConnected(conn -> conn
                        .addHandlerLast(new ReadTimeoutHandler(60, TimeUnit.SECONDS))
                        .addHandlerLast(new WriteTimeoutHandler(10, TimeUnit.SECONDS))
                );

        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .filter(logRequest())
                .filter(logResponse());
    }

    /**
     * 请求日志过滤器（DEBUG 级别）
     */
    private ExchangeFilterFunction logRequest() {
        return ExchangeFilterFunction.ofRequestProcessor(request -> {
            if (log.isDebugEnabled()) {
                log.debug("[WebClient] Request: {} {}", request.method(), request.url());
            }
            return Mono.just(request);
        });
    }

    /**
     * 响应日志过滤器（DEBUG 级别）
     */
    private ExchangeFilterFunction logResponse() {
        return ExchangeFilterFunction.ofResponseProcessor(response -> {
            if (log.isDebugEnabled()) {
                log.debug("[WebClient] Response status: {}", response.statusCode());
            }
            return Mono.just(response);
        });
    }
}
