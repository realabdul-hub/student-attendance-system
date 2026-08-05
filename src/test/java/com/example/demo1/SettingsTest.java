package com.example.demo1;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SettingsTest {

    @Test
    void roundTripsValues() throws Exception {
        Path dir = Files.createTempDirectory("settings-test");
        Path file = dir.resolve("app.properties");

        Settings s = Settings.load(file);
        s.setDbHost("192.168.1.5");
        s.setDbPort("3307");
        s.setDbPassword("secret");
        s.setDarkTheme(true);
        s.setReminderEnabled(true);
        s.setReminderTime("09:30");
        s.setFingerprintEnabled(false);
        s.save();

        Settings reloaded = Settings.load(file);
        assertEquals("192.168.1.5", reloaded.getDbHost());
        assertEquals("3307", reloaded.getDbPort());
        assertEquals("secret", reloaded.getDbPassword());
        assertTrue(reloaded.isDarkTheme());
        assertTrue(reloaded.isReminderEnabled());
        assertEquals("09:30", reloaded.getReminderTime());
        assertFalse(reloaded.isFingerprintEnabled());
    }

    @Test
    void defaultsWhenFileMissing() throws Exception {
        Path dir = Files.createTempDirectory("settings-default");
        Settings s = Settings.load(dir.resolve("nope.properties"));
        assertEquals("localhost", s.getDbHost());
        assertEquals("3306", s.getDbPort());
        assertEquals("student_attendance", s.getDbName());
        assertFalse(s.isDarkTheme());
    }
}
