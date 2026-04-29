package com.aigc.tools.datetime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("DateTimeUtils 日期时间工具测试")
class DateTimeUtilsTest {

    @Test
    @DisplayName("获取当天开始和结束时间")
    void startAndEndOfDay() {
        LocalDate today = LocalDate.of(2026, 4, 24);
        LocalDateTime start = DateTimeUtils.startOfDay(today);
        LocalDateTime end = DateTimeUtils.endOfDay(today);

        assertThat(start.getHour()).isEqualTo(0);
        assertThat(start.getMinute()).isEqualTo(0);
        assertThat(end.getHour()).isEqualTo(23);
        assertThat(end.getMinute()).isEqualTo(59);
    }

    @Test
    @DisplayName("获取本月第一天和最后一天")
    void firstAndLastDayOfMonth() {
        LocalDate date = LocalDate.of(2026, 4, 15);
        assertThat(DateTimeUtils.firstDayOfMonth(date)).isEqualTo(LocalDate.of(2026, 4, 1));
        assertThat(DateTimeUtils.lastDayOfMonth(date)).isEqualTo(LocalDate.of(2026, 4, 30));
    }

    @Test
    @DisplayName("格式化和解析日期时间")
    void formatAndParse() {
        LocalDateTime dt = LocalDateTime.of(2026, 4, 24, 10, 30, 0);
        String formatted = DateTimeUtils.format(dt);
        assertThat(formatted).isEqualTo("2026-04-24 10:30:00");

        LocalDateTime parsed = DateTimeUtils.parseDateTime(formatted);
        assertThat(parsed).isEqualTo(dt);
    }

    @Test
    @DisplayName("EpochMilli 转换")
    void epochMilliConversion() {
        LocalDateTime dt = LocalDateTime.of(2026, 4, 24, 0, 0, 0);
        long millis = DateTimeUtils.toEpochMilli(dt);
        LocalDateTime restored = DateTimeUtils.fromEpochMilli(millis);
        assertThat(restored).isEqualTo(dt);
    }
}
