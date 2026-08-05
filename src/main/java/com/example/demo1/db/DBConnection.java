package com.example.demo1.db;

import com.example.demo1.Settings;
import com.example.demo1.util.PasswordUtil;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public final class DBConnection {

    private static String url;
    private static String user;
    private static String pass;
    private static volatile boolean configured = false;

    private DBConnection() {
    }

    public static synchronized void configure(Settings settings) throws SQLException {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL JDBC driver not found", e);
        }

        String baseUrl = "jdbc:mysql://" + settings.getDbHost() + ":" + settings.getDbPort()
                + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        try (Connection c = DriverManager.getConnection(baseUrl, settings.getDbUser(), settings.getDbPassword());
             Statement st = c.createStatement()) {
            st.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + settings.getDbName()
                    + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
        }

        url = "jdbc:mysql://" + settings.getDbHost() + ":" + settings.getDbPort() + "/" + settings.getDbName()
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        user = settings.getDbUser();
        pass = settings.getDbPassword();
        configured = true;

        createTables();
        ensureDefaultAdmin();
    }

    public static Connection getConnection() throws SQLException {
        if (!configured) {
            throw new SQLException("Database is not configured. Check MySQL connection settings.");
        }
        return DriverManager.getConnection(url, user, pass);
    }

    public static boolean isConfigured() {
        return configured;
    }

    public static void testConnection(Settings settings) throws SQLException {
        String testUrl = "jdbc:mysql://" + settings.getDbHost() + ":" + settings.getDbPort() + "/"
                + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        try (Connection c = DriverManager.getConnection(testUrl, settings.getDbUser(), settings.getDbPassword())) {
            // connection acquired = OK
        }
    }

    private static void createTables() throws SQLException {
        String users = """
                CREATE TABLE IF NOT EXISTS users (
                  id INT AUTO_INCREMENT PRIMARY KEY,
                  username VARCHAR(50) NOT NULL UNIQUE,
                  full_name VARCHAR(100) NOT NULL,
                  password_hash VARCHAR(64) NOT NULL,
                  salt VARCHAR(32) NOT NULL,
                  role VARCHAR(20) NOT NULL DEFAULT 'ADMIN',
                  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )""";
        String students = """
                CREATE TABLE IF NOT EXISTS students (
                  id INT AUTO_INCREMENT PRIMARY KEY,
                  student_id VARCHAR(20) NOT NULL UNIQUE,
                  full_name VARCHAR(100) NOT NULL,
                  email VARCHAR(100),
                  phone VARCHAR(20),
                  course VARCHAR(50),
                  year_level VARCHAR(20),
                  gender VARCHAR(10),
                  dob DATE,
                  address VARCHAR(255),
                  photo_path VARCHAR(255),
                  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )""";
        String attendance = """
                CREATE TABLE IF NOT EXISTS attendance (
                  id INT AUTO_INCREMENT PRIMARY KEY,
                  student_id VARCHAR(20) NOT NULL,
                  course VARCHAR(50) NOT NULL,
                  attendance_date DATE NOT NULL,
                  status VARCHAR(10) NOT NULL,
                  time_in TIME,
                  method VARCHAR(20) DEFAULT 'MANUAL',
                  location VARCHAR(120),
                  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                  UNIQUE KEY uniq_student_date (student_id, attendance_date),
                  INDEX idx_att_student (student_id),
                  INDEX idx_att_date (attendance_date)
                )""";
        try (Connection c = getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate(users);
            st.executeUpdate(students);
            st.executeUpdate(attendance);
        }
    }

    private static void ensureDefaultAdmin() throws SQLException {
        try (Connection c = getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users")) {
            rs.next();
            if (rs.getInt(1) == 0) {
                String salt = PasswordUtil.randomSalt();
                String hash = PasswordUtil.hash("admin123", salt);
                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO users(username, full_name, password_hash, salt, role) VALUES (?,?,?,?,?)")) {
                    ps.setString(1, "admin");
                    ps.setString(2, "Administrator");
                    ps.setString(3, hash);
                    ps.setString(4, salt);
                    ps.setString(5, "ADMIN");
                    ps.executeUpdate();
                }
            }
        }
    }
}
