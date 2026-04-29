package com.aigc.tools.http;

import lombok.extern.slf4j.Slf4j;
import okhttp3.*;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * HTTP 客户端工具类（基于 OkHttp）
 * <p>
 * 提供同步 HTTP 请求封装，支持连接池、超时配置、重试。
 * 异步/响应式场景请使用 Spring WebClient。
 */
@Slf4j
public final class HttpClientUtils {

    private static final MediaType JSON_MEDIA_TYPE = MediaType.get("application/json; charset=utf-8");

    private static final OkHttpClient DEFAULT_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .connectionPool(new ConnectionPool(20, 5, TimeUnit.MINUTES))
            .retryOnConnectionFailure(true)
            .build();

    private HttpClientUtils() {}

    /**
     * GET 请求
     *
     * @param url     请求URL
     * @param headers 请求头（可为null）
     * @return 响应体字符串
     */
    public static String get(String url, Map<String, String> headers) {
        Request.Builder builder = new Request.Builder().url(url).get();
        addHeaders(builder, headers);
        return execute(builder.build());
    }

    /**
     * POST JSON 请求
     *
     * @param url     请求URL
     * @param json    请求体JSON字符串
     * @param headers 请求头（可为null）
     * @return 响应体字符串
     */
    public static String postJson(String url, String json, Map<String, String> headers) {
        RequestBody body = RequestBody.create(json, JSON_MEDIA_TYPE);
        Request.Builder builder = new Request.Builder().url(url).post(body);
        addHeaders(builder, headers);
        return execute(builder.build());
    }

    /**
     * 使用自定义超时的 GET 请求
     */
    public static String get(String url, Map<String, String> headers, Duration timeout) {
        OkHttpClient client = DEFAULT_CLIENT.newBuilder()
                .readTimeout(timeout.toMillis(), TimeUnit.MILLISECONDS)
                .build();
        Request.Builder builder = new Request.Builder().url(url).get();
        addHeaders(builder, headers);
        return execute(client, builder.build());
    }

    private static String execute(Request request) {
        return execute(DEFAULT_CLIENT, request);
    }

    private static String execute(OkHttpClient client, Request request) {
        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new RuntimeException("HTTP请求失败，状态码: " + response.code() + ", URL: " + request.url());
            }
            ResponseBody body = response.body();
            return body != null ? body.string() : null;
        } catch (IOException e) {
            throw new RuntimeException("HTTP请求异常: " + request.url(), e);
        }
    }

    private static void addHeaders(Request.Builder builder, Map<String, String> headers) {
        if (headers != null) {
            headers.forEach(builder::addHeader);
        }
    }
}
