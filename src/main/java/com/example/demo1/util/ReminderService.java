package com.example.demo1.util;

import com.example.demo1.Settings;
import javafx.application.Platform;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Timer;
import java.util.TimerTask;

public final class ReminderService {

    private static Timer timer;
    private static Runnable handler;

    private ReminderService() {
    }

    public static synchronized void start(Settings settings, Runnable onReminder) {
        handler = onReminder;
        stop();
        if (!settings.isReminderEnabled()) {
            return;
        }
        LocalTime time = parseTime(settings.getReminderTime());
        if (time == null) {
            return;
        }
        timer = new Timer("AttendanceReminder", true);
        long delay = nextDelayMillis(time);
        timer.schedule(new TimerTask() {
            @Override
            public void run() {
                if (handler != null) {
                    Platform.runLater(handler);
                }
            }
        }, delay, Duration.ofDays(1).toMillis());
    }

    public static synchronized void stop() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }

    public static void remindNow() {
        if (handler != null) {
            Platform.runLater(handler);
        }
    }

    private static long nextDelayMillis(LocalTime time) {
        LocalDateTime next = LocalDate.now().atTime(time);
        LocalDateTime now = LocalDateTime.now();
        if (next.isBefore(now) || next.equals(now)) {
            next = next.plusDays(1);
        }
        return Duration.between(now, next).toMillis();
    }

    private static LocalTime parseTime(String value) {
        try {
            return LocalTime.parse(value.trim());
        } catch (Exception e) {
            return null;
        }
    }
}
