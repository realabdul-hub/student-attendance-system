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

        String baseUrl = buildUrl(settings, false);
        String candidateUrl = buildUrl(settings, true);
        String candidateUser = settings.getDbUser();
        String candidatePass = settings.getDbPassword();

        // 1. Verify the server is reachable and the account can log in (no database selected yet).
        try (Connection c = DriverManager.getConnection(baseUrl, candidateUser, candidatePass);
             Statement st = c.createStatement()) {
            try {
                st.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + settings.getDbName()
                        + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            } catch (SQLException ignored) {
                // Hosted MySQL usually pre-creates the database and the account may not be allowed to run
                // CREATE DATABASE. If the database really does not exist, the per-database connection below
                // fails with a clear error.
            }
        }

        // 2. Validate the full configuration (schema + admin) WITHOUT touching the current live state.
        // Only if every step succeeds below do we swap the active connection. Otherwise the app keeps
        // working against the previously configured database instead of going half-broken.
        try (Connection c = DriverManager.getConnection(candidateUrl, candidateUser, candidatePass)) {
            createTables(c);
            migrate(c);
            ensureDefaultAdmin(c);
        }

        url = candidateUrl;
        user = candidateUser;
        pass = candidatePass;
        configured = true;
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
        try (Connection c = DriverManager.getConnection(
                buildUrl(settings, false), settings.getDbUser(), settings.getDbPassword())) {
            // connection acquired = OK
        }
    }

    private static String buildUrl(Settings settings, boolean includeDb) {
        StringBuilder sb = new StringBuilder("jdbc:mysql://")
                .append(settings.getDbHost()).append(":").append(settings.getDbPort());
        if (includeDb) {
            sb.append("/").append(settings.getDbName());
        }
        sb.append("?useSSL=").append(settings.isDbUseSsl())
                .append("&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        return sb.toString();
    }

    private static void createTables(Connection c) throws SQLException {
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
                  faculty VARCHAR(80),
                  department VARCHAR(80),
                  program VARCHAR(80),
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
                  faculty VARCHAR(80),
                  department VARCHAR(80),
                  program VARCHAR(80),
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
        try (Statement st = c.createStatement()) {
            st.executeUpdate(users);
            st.executeUpdate(students);
            st.executeUpdate(attendance);
        }
    }

    /** Adds columns introduced in later versions (student faculty/department/program filters). */
    private static void migrate(Connection c) throws SQLException {
        ensureColumn(c, "students", "faculty", "VARCHAR(80)");
        ensureColumn(c, "students", "department", "VARCHAR(80)");
        ensureColumn(c, "students", "program", "VARCHAR(80)");
        ensureColumn(c, "attendance", "faculty", "VARCHAR(80)");
        ensureColumn(c, "attendance", "department", "VARCHAR(80)");
        ensureColumn(c, "attendance", "program", "VARCHAR(80)");
    }

    private static void ensureColumn(Connection c, String table, String column, String ddl) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT COUNT(*) FROM information_schema.columns "
                        + "WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?")) {
            ps.setString(1, table);
            ps.setString(2, column);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                if (rs.getInt(1) == 0) {
                    try (Statement st = c.createStatement()) {
                        st.executeUpdate("ALTER TABLE `" + table + "` ADD COLUMN `" + column + "` " + ddl);
                    }
                }
            }
        }
    }

    private static void ensureDefaultAdmin(Connection c) throws SQLException {
        try (Statement st = c.createStatement();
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
