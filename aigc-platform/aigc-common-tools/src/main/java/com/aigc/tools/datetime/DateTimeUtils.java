package com.aigc.tools.datetime;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;

/**
 * 日期时间工具类
 * <p>
 * 统一使用 Asia/Shanghai 时区，所有时间操作基于此时区。
 */
public final class DateTimeUtils {

    public static final ZoneId ZONE_SHANGHAI = ZoneId.of("Asia/Shanghai");
    public static final ZoneId ZONE_UTC = ZoneId.of("UTC");

    public static final DateTimeFormatter DATETIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZONE_SHANGHAI);
    public static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZONE_SHANGHAI);
    public static final DateTimeFormatter COMPACT_FORMATTER =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmss").withZone(ZONE_SHANGHAI);

    private DateTimeUtils() {}

    // ==================== 获取当前时间 ====================

    public static LocalDateTime now() {
        return LocalDateTime.now(ZONE_SHANGHAI);
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE_SHANGHAI);
    }

    public static Instant nowInstant() {
        return Instant.now();
    }

    // ==================== 格式化 ====================

    public static String format(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) : null;
    }

    public static String format(LocalDate date) {
        return date != null ? date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd")) : null;
    }

    public static String formatCompact(LocalDateTime dateTime) {
        return dateTime != null ? dateTime.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) : null;
    }

    // ==================== 解析 ====================

    public static LocalDateTime parseDateTime(String dateTimeStr) {
        return LocalDateTime.parse(dateTimeStr, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }

    public static LocalDate parseDate(String dateStr) {
        return LocalDate.parse(dateStr, DateTimeFormatter.ofPattern("yyyy-MM-dd"));
    }

    // ==================== 时间范围 ====================

    /**
     * 获取某天的开始时间（00:00:00）
     */
    public static LocalDateTime startOfDay(LocalDate date) {
        return date.atStartOfDay();
    }

    /**
     * 获取某天的结束时间（23:59:59.999999999）
     */
    public static LocalDateTime endOfDay(LocalDate date) {
        return date.atTime(LocalTime.MAX);
    }

    /**
     * 获取本月第一天
     */
    public static LocalDate firstDayOfMonth(LocalDate date) {
        return date.with(TemporalAdjusters.firstDayOfMonth());
    }

    /**
     * 获取本月最后一天
     */
    public static LocalDate lastDayOfMonth(LocalDate date) {
        return date.with(TemporalAdjusters.lastDayOfMonth());
    }

    /**
     * 获取上月第一天
     */
    public static LocalDate firstDayOfLastMonth() {
        return today().minusMonths(1).with(TemporalAdjusters.firstDayOfMonth());
    }

    /**
     * 获取上月最后一天
     */
    public static LocalDate lastDayOfLastMonth() {
        return today().minusMonths(1).with(TemporalAdjusters.lastDayOfMonth());
    }

    // ==================== 时间差计算 ====================

    public static long daysBetween(LocalDate start, LocalDate end) {
        return ChronoUnit.DAYS.between(start, end);
    }

    public static long secondsBetween(LocalDateTime start, LocalDateTime end) {
        return ChronoUnit.SECONDS.between(start, end);
    }

    // ==================== 时区转换 ====================

    public static LocalDateTime utcToShanghai(LocalDateTime utcTime) {
        return utcTime.atZone(ZONE_UTC).withZoneSameInstant(ZONE_SHANGHAI).toLocalDateTime();
    }

    public static LocalDateTime shanghaiToUtc(LocalDateTime shanghaiTime) {
        return shanghaiTime.atZone(ZONE_SHANGHAI).withZoneSameInstant(ZONE_UTC).toLocalDateTime();
    }

    public static long toEpochMilli(LocalDateTime dateTime) {
        return dateTime.atZone(ZONE_SHANGHAI).toInstant().toEpochMilli();
    }

    public static LocalDateTime fromEpochMilli(long epochMilli) {
        return Instant.ofEpochMilli(epochMilli).atZone(ZONE_SHANGHAI).toLocalDateTime();
    }
}
