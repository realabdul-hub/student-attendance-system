package com.example.demo1.util;

import java.sql.Time;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class DateUtil {

    public static final DateTimeFormatter DISPLAY = DateTimeFormatter.ofPattern("dd MMM yyyy");

    private DateUtil() {
    }

    public static java.sql.Date toSql(LocalDate date) {
        return date == null ? null : java.sql.Date.valueOf(date);
    }

    public static LocalDate fromSql(java.sql.Date date) {
        return date == null ? null : date.toLocalDate();
    }

    public static Time toSqlTime(LocalTime time) {
        return time == null ? null : Time.valueOf(time);
    }

    public static LocalTime fromSqlTime(Time time) {
        return time == null ? null : time.toLocalTime();
    }

    public static String format(LocalDate date) {
        return date == null ? "" : date.format(DISPLAY);
    }

    public static LocalDate parse(String text) {
        if (text == null || text.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text.trim());
        } catch (Exception e) {
            return null;
        }
    }
}
