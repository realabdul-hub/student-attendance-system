package com.example.demo1;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Settings {

    public static final String FILE_NAME = "app.properties";

    private final Path file;
    private final Properties props = new Properties();

    private Settings(Path file) {
        this.file = file;
    }

    public static Settings load() {
        return load(AppPaths.appDir().resolve(FILE_NAME));
    }

    static Settings load(Path file) {
        Settings settings = new Settings(file);
        try {
            if (Files.exists(file)) {
                try (InputStream in = Files.newInputStream(file)) {
                    settings.props.load(in);
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return settings;
    }

    public void save() {
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream out = Files.newOutputStream(file)) {
                props.store(out, "Student Attendance System settings");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public String get(String key, String def) {
        return props.getProperty(key, def);
    }

    public void set(String key, String value) {
        props.setProperty(key, value == null ? "" : value);
    }

    public boolean getBool(String key, boolean def) {
        String v = props.getProperty(key);
        return v == null ? def : Boolean.parseBoolean(v);
    }

    public void setBool(String key, boolean value) {
        props.setProperty(key, String.valueOf(value));
    }

    public int getInt(String key, int def) {
        try {
            return Integer.parseInt(props.getProperty(key));
        } catch (Exception e) {
            return def;
        }
    }

    // ----- Database -----
    public String getDbHost() { return get("db.host", "localhost"); }
    public void setDbHost(String v) { set("db.host", v); }
    public String getDbPort() { return get("db.port", "3306"); }
    public void setDbPort(String v) { set("db.port", v); }
    public String getDbName() { return get("db.name", "student_attendance"); }
    public void setDbName(String v) { set("db.name", v); }
    public String getDbUser() { return get("db.user", "root"); }
    public void setDbUser(String v) { set("db.user", v); }
    public String getDbPassword() { return get("db.password", ""); }
    public void setDbPassword(String v) { set("db.password", v); }
    public boolean isDbUseSsl() { return getBool("db.useSsl", false); }
    public void setDbUseSsl(boolean v) { setBool("db.useSsl", v); }

    // ----- Appearance -----
    public boolean isDarkTheme() { return getBool("theme.dark", false); }
    public void setDarkTheme(boolean v) { setBool("theme.dark", v); }

    // ----- Email (SMTP) -----
    public String getEmailHost() { return get("email.host", ""); }
    public void setEmailHost(String v) { set("email.host", v); }
    public String getEmailPort() { return get("email.port", "587"); }
    public void setEmailPort(String v) { set("email.port", v); }
    public String getEmailUser() { return get("email.user", ""); }
    public void setEmailUser(String v) { set("email.user", v); }
    public String getEmailPassword() { return get("email.password", ""); }
    public void setEmailPassword(String v) { set("email.password", v); }
    public boolean isEmailStartTls() { return getBool("email.starttls", true); }
    public void setEmailStartTls(boolean v) { setBool("email.starttls", v); }

    // ----- Reminders -----
    public boolean isReminderEnabled() { return getBool("reminder.enabled", false); }
    public void setReminderEnabled(boolean v) { setBool("reminder.enabled", v); }
    public String getReminderTime() { return get("reminder.time", "08:00"); }
    public void setReminderTime(String v) { set("reminder.time", v); }

    // ----- Fingerprint -----
    public boolean isFingerprintEnabled() { return getBool("fingerprint.enabled", false); }
    public void setFingerprintEnabled(boolean v) { setBool("fingerprint.enabled", v); }
    public String getFingerprintId() { return get("fingerprint.mockId", ""); }
    public void setFingerprintId(String v) { set("fingerprint.mockId", v); }
    public boolean isFingerprintEnrolled() { return !getFingerprintId().isEmpty(); }
}
