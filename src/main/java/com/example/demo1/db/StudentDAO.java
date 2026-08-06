package com.example.demo1.db;

import com.example.demo1.model.Student;
import com.example.demo1.util.DateUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class StudentDAO {

    public List<Student> findAll() throws SQLException {
        List<Student> list = new ArrayList<>();
        String sql = "SELECT * FROM students ORDER BY full_name";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(map(rs));
            }
        }
        return list;
    }

    public Student findById(int id) throws SQLException {
        String sql = "SELECT * FROM students WHERE id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        }
        return null;
    }

    public List<Student> search(String query) throws SQLException {
        List<Student> list = new ArrayList<>();
        String sql = """
                SELECT * FROM students
                WHERE student_id LIKE ? OR full_name LIKE ? OR email LIKE ? OR course LIKE ?
                   OR faculty LIKE ? OR department LIKE ? OR program LIKE ?
                ORDER BY full_name
                """;
        String like = "%" + (query == null ? "" : query.trim()) + "%";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 1; i <= 7; i++) {
                ps.setString(i, like);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    public boolean exists(String studentId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM students WHERE student_id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1) > 0;
            }
        }
    }

    public boolean insert(Student s) throws SQLException {
        if (exists(s.getStudentId())) {
            return false;
        }
        String sql = """
                INSERT INTO students(student_id, full_name, email, phone, faculty, department, program, course,
                                     year_level, gender, dob, address, photo_path)
                VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)
                """;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, s.getStudentId());
            ps.setString(2, s.getFullName());
            ps.setString(3, s.getEmail());
            ps.setString(4, s.getPhone());
            ps.setString(5, s.getFaculty());
            ps.setString(6, s.getDepartment());
            ps.setString(7, s.getProgram());
            ps.setString(8, s.getCourse());
            ps.setString(9, s.getYearLevel());
            ps.setString(10, s.getGender());
            ps.setDate(11, DateUtil.toSql(s.getDob()));
            ps.setString(12, s.getAddress());
            ps.setString(13, s.getPhotoPath());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    s.setId(keys.getInt(1));
                }
            }
            return true;
        }
    }

    public boolean update(Student s) throws SQLException {
        String sql = """
                UPDATE students SET student_id = ?, full_name = ?, email = ?, phone = ?, faculty = ?,
                department = ?, program = ?, course = ?, year_level = ?, gender = ?, dob = ?, address = ?, photo_path = ?
                WHERE id = ?
                """;
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, s.getStudentId());
            ps.setString(2, s.getFullName());
            ps.setString(3, s.getEmail());
            ps.setString(4, s.getPhone());
            ps.setString(5, s.getFaculty());
            ps.setString(6, s.getDepartment());
            ps.setString(7, s.getProgram());
            ps.setString(8, s.getCourse());
            ps.setString(9, s.getYearLevel());
            ps.setString(10, s.getGender());
            ps.setDate(11, DateUtil.toSql(s.getDob()));
            ps.setString(12, s.getAddress());
            ps.setString(13, s.getPhotoPath());
            ps.setInt(14, s.getId());
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(int id) throws SQLException {
        String sql = "DELETE FROM students WHERE id = ?";
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public List<String> distinctFaculties() throws SQLException {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT faculty FROM students WHERE faculty IS NOT NULL AND faculty <> '' ORDER BY faculty";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(rs.getString(1));
            }
        }
        return list;
    }

    public List<String> distinctDepartments() throws SQLException {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT department FROM students WHERE department IS NOT NULL AND department <> '' ORDER BY department";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(rs.getString(1));
            }
        }
        return list;
    }

    public List<String> distinctPrograms() throws SQLException {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT program FROM students WHERE program IS NOT NULL AND program <> '' ORDER BY program";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(rs.getString(1));
            }
        }
        return list;
    }

    public List<String> distinctCourses() throws SQLException {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT course FROM students WHERE course IS NOT NULL AND course <> '' ORDER BY course";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                list.add(rs.getString(1));
            }
        }
        return list;
    }

    public Map<String, Integer> countByCourse() throws SQLException {
        Map<String, Integer> map = new LinkedHashMap<>();
        String sql = "SELECT course, COUNT(*) FROM students GROUP BY course ORDER BY COUNT(*) DESC";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                map.put(rs.getString(1), rs.getInt(2));
            }
        }
        return map;
    }

    public int count() throws SQLException {
        String sql = "SELECT COUNT(*) FROM students";
        try (Connection c = DBConnection.getConnection();
             Statement st = c.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private Student map(ResultSet rs) throws SQLException {
        Student s = new Student();
        s.setId(rs.getInt("id"));
        s.setStudentId(rs.getString("student_id"));
        s.setFullName(rs.getString("full_name"));
        s.setEmail(rs.getString("email"));
        s.setPhone(rs.getString("phone"));
        s.setFaculty(rs.getString("faculty"));
        s.setDepartment(rs.getString("department"));
        s.setProgram(rs.getString("program"));
        s.setCourse(rs.getString("course"));
        s.setYearLevel(rs.getString("year_level"));
        s.setGender(rs.getString("gender"));
        s.setDob(DateUtil.fromSql(rs.getDate("dob")));
        s.setAddress(rs.getString("address"));
        s.setPhotoPath(rs.getString("photo_path"));
        return s;
    }
}
