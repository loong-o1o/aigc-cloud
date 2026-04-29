package com.aigc.base.result;

import com.aigc.base.enums.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("Result 统一响应体测试")
class ResultTest {

    @Test
    @DisplayName("成功响应 - 无数据")
    void success_noData() {
        Result<Void> result = Result.success();
        assertThat(result.getCode()).isEqualTo(0);
        assertThat(result.getMessage()).isEqualTo("成功");
        assertThat(result.getData()).isNull();
        assertThat(result.isSuccess()).isTrue();
    }

    @Test
    @DisplayName("成功响应 - 带数据")
    void success_withData() {
        String data = "test data";
        Result<String> result = Result.success(data);
        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getData()).isEqualTo(data);
    }

    @Test
    @DisplayName("失败响应 - 使用ErrorCode")
    void fail_withErrorCode() {
        Result<Void> result = Result.fail(ErrorCode.PARAM_ERROR);
        assertThat(result.getCode()).isEqualTo(1001);
        assertThat(result.getMessage()).isEqualTo("参数错误");
        assertThat(result.isSuccess()).isFalse();
    }

    @Test
    @DisplayName("失败响应 - 自定义错误信息")
    void fail_withCustomMessage() {
        Result<Void> result = Result.fail(ErrorCode.PARAM_ERROR, "用户名不能为空");
        assertThat(result.getCode()).isEqualTo(1001);
        assertThat(result.getMessage()).isEqualTo("用户名不能为空");
    }

    @Test
    @DisplayName("设置TraceId")
    void withTraceId() {
        Result<String> result = Result.success("data").withTraceId("trace-123");
        assertThat(result.getTraceId()).isEqualTo("trace-123");
    }
}
