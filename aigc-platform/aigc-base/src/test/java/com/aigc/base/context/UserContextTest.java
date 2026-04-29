package com.aigc.base.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("UserContext 用户上下文测试")
class UserContextTest {

    @AfterEach
    void cleanup() {
        UserContext.clear();
    }

    @Test
    @DisplayName("设置和获取用户信息")
    void setAndGet() {
        UserContext.UserInfo userInfo = UserContext.UserInfo.builder()
                .userId(1001L)
                .tenantId(100L)
                .username("testuser")
                .roles(List.of("USER"))
                .build();

        UserContext.set(userInfo);

        assertThat(UserContext.getUserId()).isEqualTo(1001L);
        assertThat(UserContext.getTenantId()).isEqualTo(100L);
        assertThat(TenantContext.get()).isEqualTo(100L);
    }

    @Test
    @DisplayName("清理后上下文为空")
    void clearContext() {
        UserContext.set(UserContext.UserInfo.builder().userId(1L).tenantId(1L).build());
        UserContext.clear();

        assertThat(UserContext.getUserId()).isNull();
        assertThat(TenantContext.get()).isNull();
    }

    @Test
    @DisplayName("角色判断")
    void hasRole() {
        UserContext.set(UserContext.UserInfo.builder()
                .userId(1L)
                .tenantId(1L)
                .roles(List.of("USER", "VIP"))
                .build());

        assertThat(UserContext.hasRole("USER")).isTrue();
        assertThat(UserContext.hasRole("ADMIN")).isFalse();
    }
}
