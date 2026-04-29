package com.aigc.tools.validation;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("ValidationUtils 参数校验工具测试")
class ValidationUtilsTest {

    @Test
    @DisplayName("手机号校验")
    void phoneValidation() {
        assertThat(ValidationUtils.isPhone("13812345678")).isTrue();
        assertThat(ValidationUtils.isPhone("19912345678")).isTrue();
        assertThat(ValidationUtils.isPhone("12345678901")).isFalse(); // 1开头但第二位是2
        assertThat(ValidationUtils.isPhone("1381234567")).isFalse();  // 10位
        assertThat(ValidationUtils.isPhone(null)).isFalse();
    }

    @Test
    @DisplayName("邮箱校验")
    void emailValidation() {
        assertThat(ValidationUtils.isEmail("user@example.com")).isTrue();
        assertThat(ValidationUtils.isEmail("user.name+tag@domain.co")).isTrue();
        assertThat(ValidationUtils.isEmail("invalid-email")).isFalse();
        assertThat(ValidationUtils.isEmail("@domain.com")).isFalse();
    }

    @Test
    @DisplayName("手机号脱敏")
    void maskPhone() {
        assertThat(ValidationUtils.maskPhone("13812345678")).isEqualTo("138****5678");
    }

    @Test
    @DisplayName("邮箱脱敏")
    void maskEmail() {
        assertThat(ValidationUtils.maskEmail("user@example.com")).isEqualTo("us***@example.com");
    }
}
