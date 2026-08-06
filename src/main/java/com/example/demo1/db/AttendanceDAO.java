package com.example.demo1.db;

import com.example.demo1.model.Attendance;
import com.example.demo1.util.DateUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AttendanceDAO {

    /** Replaces all attendance for the given course + date with the supplied records (upsert for a session). */
    public void saveSession(List<Attendance> records) throws SQLException {
        if (records == null || records.isEmpty()) {
            return;
        }
        String course = records.get(0).getCourse();
        LocalDate date = records.get(0).getDate();
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement del = c.prepareStatement(
                    "DELETE FROM attendance WHERE course = ? AND attendance_date = ?")) {
                del.setString(1, course);
                del.setDate(2, DateUtil.toSql(date));
                del.executeUpdate();
            }
            String sql = """
                    INSERT INTO attendance(student_id, course, faculty, department, program,
                                           attendance_date, status, time_in, method, location)
                    VALUES (?,?,?,?,?,?,?,?,?,?)
                    """;
            try (PreparedStatement ins = c.prepareStatement(sql)) {
                for (Attendance a : records) {
                    ins.setString(1, a.getStudentId());
                    ins.setString(2, a.getCourse());
                    ins.setString(3, a.getFaculty());
                    ins.setString(4, a.getDepartment());
                    ins.setString(5, a.getProgram());
                    ins.setDate(6, DateUtil.toSql(a.getDate()));
                    ins.setString(7, a.getStatus());
                    ins.setTime(8, DateUtil.toSqlTime(a.getTimeIn()));
                    ins.setString(9, a.getMethod());
                    ins.setString(10, a.getLocation());
                    ins.addBatch();
                }
                ins.executeBatch();
            }
            c.commit();
        }
    }

    /** Marks a single record (QR / fingerprint / manual / student self-mark). Updates if the student already has a record that date. */
    public void markSingle(Attendance a) throws SQLException {
        String upsert = """
                INSERT INTO attendance(student_id, course, faculty, department, program,
                                       attendance_date, status, time_in, method, location)
                VALUES (?,?,?,?,?,?,?,?,?,?)
                ON DUPLICATE KEY UPDATE
                  course = VALUES(course),
                  faculty = VALUES(faculty), department = VALUES(department), program = VALUES(program),
                  status = VALUES(status), time_in = VALUES(time_in), method = VALUES(method), location = VALUES(location)
                """;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(upsert)) {
            ps.setString(1, a.getStudentId());
            ps.setString(2, a.getCourse());
            ps.setString(3, a.getFaculty());
            ps.setString(4, a.getDepartment());
            ps.setString(5, a.getProgram());
            ps.setDate(6, DateUtil.toSql(a.getDate()));
            ps.setString(7, a.getStatus());
            ps.setTime(8, DateUtil.toSqlTime(a.getTimeIn()));
            ps.setString(9, a.getMethod());
            ps.setString(10, a.getLocation());
            ps.executeUpdate();
        }
    }

    public List<Attendance> findByFilters(String course, LocalDate from, LocalDate to, String search) throws SQLException {
        return findByFilters("", "", "", course, from, to, search);
    }

    public List<Attendance> findByFilters(String faculty, String department, String program,
                                          String course, LocalDate from, LocalDate to, String search) throws SQLException {
        List<Attendance> list = new ArrayList<>();
        String sql = """
                SELECT a.*, s.full_name AS student_name
                FROM attendance a
                LEFT JOIN students s ON s.student_id = a.student_id
                WHERE (? = '' OR a.faculty = ?)
                  AND (? = '' OR a.department = ?)
                  AND (? = '' OR a.program = ?)
                  AND (? = '' OR a.course = ?)
                  AND a.attendance_date >= ? AND a.attendance_date <= ?
                  AND (? = '' OR a.student_id LIKE ? OR s.full_name LIKE ? OR a.status LIKE ?)
                ORDER BY a.attendance_date DESC, s.full_name
                """;
        String like = "%" + (search == null ? "" : search.trim()) + "%";
        String f = nvl(faculty), d = nvl(department), p = nvl(program), c = nvl(course);
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, f); ps.setString(2, f);
            ps.setString(3, d); ps.setString(4, d);
            ps.setString(5, p); ps.setString(6, p);
            ps.setString(7, c); ps.setString(8, c);
            ps.setDate(9, DateUtil.toSql(from == null ? LocalDate.of(1900, 1, 1) : from));
            ps.setDate(10, DateUtil.toSql(to == null ? LocalDate.of(2099, 12, 31) : to));
            ps.setString(11, like);
            ps.setString(12, like);
            ps.setString(13, like);
            ps.setString(14, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public Attendance findStudentOnDate(String studentId, LocalDate date) throws SQLException {
        String sql = "SELECT * FROM attendance WHERE student_id = ? AND attendance_date = ? LIMIT 1";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, studentId);
            ps.setDate(2, DateUtil.toSql(date));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        }
        return null;
    }

    public List<String> distinctCourses() throws SQLException {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT course FROM attendance WHERE course IS NOT NULL AND course <> '' ORDER BY course";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(rs.getString(1));
            }
        }
        return list;
    }

    public long[] summary(String course, LocalDate from, LocalDate to, String search) throws SQLException {
        return summary("", "", "", course, from, to, search);
    }

    public long[] summary(String faculty, String department, String program,
                          String course, LocalDate from, LocalDate to, String search) throws SQLException {
        String sql = """
                SELECT COUNT(*) AS total,
                       SUM(CASE WHEN status = 'PRESENT' OR status = 'LATE' THEN 1 ELSE 0 END) AS present,
                       SUM(CASE WHEN status = 'ABSENT' THEN 1 ELSE 0 END) AS absent,
                       SUM(CASE WHEN status = 'LATE' THEN 1 ELSE 0 END) AS late
                FROM attendance a
                LEFT JOIN students s ON s.student_id = a.student_id
                WHERE (? = '' OR a.faculty = ?)
                  AND (? = '' OR a.department = ?)
                  AND (? = '' OR a.program = ?)
                  AND (? = '' OR a.course = ?)
                  AND a.attendance_date >= ? AND a.attendance_date <= ?
                  AND (? = '' OR a.student_id LIKE ? OR s.full_name LIKE ?)
                """;
        String like = "%" + (search == null ? "" : search.trim()) + "%";
        String f = nvl(faculty), d = nvl(department), p = nvl(program), c = nvl(course);
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, f); ps.setString(2, f);
            ps.setString(3, d); ps.setString(4, d);
            ps.setString(5, p); ps.setString(6, p);
            ps.setString(7, c); ps.setString(8, c);
            ps.setDate(9, DateUtil.toSql(from == null ? LocalDate.of(1900, 1, 1) : from));
            ps.setDate(10, DateUtil.toSql(to == null ? LocalDate.of(2099, 12, 31) : to));
            ps.setString(11, like);
            ps.setString(12, like);
            ps.setString(13, like);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                long total = rs.getLong("total");
                long present = rs.getLong("present");
                long absent = rs.getLong("absent");
                long late = rs.getLong("late");
                if (rs.wasNull()) {
                    total = 0;
                }
                return new long[]{total, present, absent, late};
            }
        }
    }

    public Map<String, Integer> presentByCourse(LocalDate from, LocalDate to) throws SQLException {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = """
                SELECT a.course, SUM(CASE WHEN a.status = 'PRESENT' OR a.status = 'LATE' THEN 1 ELSE 0 END) AS present,
                       COUNT(*) AS total
                FROM attendance a
                WHERE a.attendance_date >= ? AND a.attendance_date <= ?
                GROUP BY a.course ORDER BY a.course
                """;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, DateUtil.toSql(from == null ? LocalDate.of(1900, 1, 1) : from));
            ps.setDate(2, DateUtil.toSql(to == null ? LocalDate.of(2099, 12, 31) : to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int total = rs.getInt("total");
                    int present = rs.getInt("present");
                    int pct = total == 0 ? 0 : (int) Math.round(present * 100.0 / total);
                    map.put(rs.getString("course"), pct);
                }
            }
        }
        return map;
    }

    /** Attendance percentage per day for the line chart. */
    public Map<LocalDate, Integer> rateOverTime(String course, LocalDate from, LocalDate to) throws SQLException {
        Map<LocalDate, Integer> map = new LinkedHashMap<>();
        String sql = """
                SELECT a.attendance_date,
                       COUNT(*) AS total,
                       SUM(CASE WHEN a.status = 'PRESENT' OR a.status = 'LATE' THEN 1 ELSE 0 END) AS present
                FROM attendance a
                WHERE (? = '' OR a.course = ?) AND a.attendance_date >= ? AND a.attendance_date <= ?
                GROUP BY a.attendance_date ORDER BY a.attendance_date
                """;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, course == null ? "" : course);
            ps.setString(2, course == null ? "" : course);
            ps.setDate(3, DateUtil.toSql(from == null ? LocalDate.of(1900, 1, 1) : from));
            ps.setDate(4, DateUtil.toSql(to == null ? LocalDate.of(2099, 12, 31) : to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int total = rs.getInt("total");
                    int present = rs.getInt("present");
                    int pct = total == 0 ? 0 : (int) Math.round(present * 100.0 / total);
                    map.put(rs.getDate("attendance_date").toLocalDate(), pct);
                }
            }
        }
        return map;
    }

    public long todayPresentCount() throws SQLException {
        String sql = "SELECT COUNT(*) FROM attendance WHERE attendance_date = ? AND status IN ('PRESENT','LATE')";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, DateUtil.toSql(LocalDate.now()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    private Attendance map(ResultSet rs) throws SQLException {
        Attendance a = new Attendance();
        a.setId(rs.getInt("id"));
        a.setStudentId(rs.getString("student_id"));
        a.setCourse(rs.getString("course"));
        a.setFaculty(rs.getString("faculty"));
        a.setDepartment(rs.getString("department"));
        a.setProgram(rs.getString("program"));
        a.setDate(DateUtil.fromSql(rs.getDate("attendance_date")));
        a.setStatus(rs.getString("status"));
        a.setTimeIn(DateUtil.fromSqlTime(rs.getTime("time_in")));
        a.setMethod(rs.getString("method"));
        a.setLocation(rs.getString("location"));
        try {
            a.setStudentName(rs.getString("student_name"));
        } catch (SQLException ignored) {
            // column only present in joined queries
        }
        return a;
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }
}
