package com.example.demo1;

import com.example.demo1.db.AttendanceDAO;
import com.example.demo1.db.DBConnection;
import com.example.demo1.db.StudentDAO;
import com.example.demo1.db.UserDAO;
import com.example.demo1.model.Attendance;
import com.example.demo1.model.Student;
import com.example.demo1.model.User;
import com.example.demo1.util.PasswordUtil;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end tests against a real MySQL server. Uses an isolated
 * {@code student_attendance_test} database so the app's own data is untouched.
 * Automatically skipped when MySQL is not reachable with the configured credentials.
 */
@EnabledIf("mysqlAvailable")
class DaoIntegrationTest {

    private static final String HOST = System.getProperty("test.mysql.host", "localhost");
    private static final String PORT = System.getProperty("test.mysql.port", "3306");
    private static final String USER = System.getProperty("test.mysql.user", "root");
    private static final String PASSWORD = System.getProperty("test.mysql.password", "Ratty@35");
    private static final String DB = System.getProperty("test.mysql.db", "student_attendance_test");

    static boolean mysqlAvailable() {
        try {
            DriverManager.setLoginTimeout(5);
            try (Connection c = DriverManager.getConnection(
                    "jdbc:mysql://" + HOST + ":" + PORT + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                    USER, PASSWORD)) {
                return c.isValid(2);
            }
        } catch (Exception e) {
            return false;
        }
    }

    @BeforeAll
    static void configure() throws Exception {
        Settings s = Settings.load(Files.createTempDirectory("dao-test").resolve("app.properties"));
        s.setDbHost(HOST);
        s.setDbPort(PORT);
        s.setDbUser(USER);
        s.setDbPassword(PASSWORD);
        s.setDbName(DB);
        DBConnection.configure(s);

        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("SET FOREIGN_KEY_CHECKS=0");
            st.executeUpdate("DROP TABLE IF EXISTS attendance");
            st.executeUpdate("DROP TABLE IF EXISTS students");
            st.executeUpdate("DROP TABLE IF EXISTS users");
            st.executeUpdate("SET FOREIGN_KEY_CHECKS=1");
        }
        DBConnection.configure(s);
    }

    @AfterAll
    static void cleanup() throws Exception {
        try (Connection c = DriverManager.getConnection(
                "jdbc:mysql://" + HOST + ":" + PORT + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                USER, PASSWORD);
             Statement st = c.createStatement()) {
            st.executeUpdate("DROP DATABASE IF EXISTS `" + DB + "`");
        }
    }

    @AfterEach
    void wipeData() throws Exception {
        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM attendance");
            st.executeUpdate("DELETE FROM students");
        }
    }

    @Test
    void defaultAdminIsSeeded() throws Exception {
        User admin = new UserDAO().findByUsername("admin");
        assertNotNull(admin);
        assertEquals("ADMIN", admin.getRole());
        assertTrue(PasswordUtil.verify("admin123", admin.getSalt(), admin.getPasswordHash()));
        assertFalse(PasswordUtil.verify("wrong", admin.getSalt(), admin.getPasswordHash()));
    }

    @Test
    void authenticatesCorrectCredentialsOnly() throws Exception {
        UserDAO dao = new UserDAO();
        assertNotNull(dao.authenticate("admin", "admin123"));
        assertNull(dao.authenticate("admin", "wrong-password"));
        assertNull(dao.authenticate("ghost", "admin123"));
    }

    @Test
    void changePasswordInvalidatesOldAndEnablesNew() throws Exception {
        UserDAO dao = new UserDAO();
        assertTrue(dao.createUser("teacher1", "Teacher One", "oldpass123", "TEACHER"));
        assertFalse(dao.createUser("teacher1", "Teacher One", "again", "TEACHER"), "duplicate username rejected");

        assertNotNull(dao.authenticate("teacher1", "oldpass123"));
        assertNull(dao.authenticate("teacher1", "newpass456"));
        assertTrue(dao.changePassword("teacher1", "newpass456"));
        assertNull(dao.authenticate("teacher1", "oldpass123"), "old password must no longer work");
        assertNotNull(dao.authenticate("teacher1", "newpass456"));
    }

    @Test
    void userDeleteRemovesAccountAndReportsAdmins() throws Exception {
        UserDAO dao = new UserDAO();
        assertTrue(dao.createUser("temp_ops", "Temp Ops", "temp1234", "TEACHER"));
        User created = dao.findByUsername("temp_ops");
        assertNotNull(created);

        assertTrue(dao.delete(created.getId()));
        assertNull(dao.findByUsername("temp_ops"), "deleted user must no longer resolve");
        assertTrue(dao.countAdmins() >= 1, "at least the seeded admin must remain");
    }

    @Test
    void studentCrudSearchAndDelete() throws Exception {
        StudentDAO dao = new StudentDAO();
        Student s = new Student();
        s.setStudentId("IT-2024-001");
        s.setFullName("Alice Wanjiru");
        s.setEmail("alice@example.com");
        s.setPhone("0712-000000");
        s.setFaculty("Applied Sciences");
        s.setDepartment("Computer Science");
        s.setProgram("BSc Computer Science");
        s.setCourse("Computer Science");
        s.setYearLevel("Year 2");
        s.setGender("Female");
        s.setDob(LocalDate.of(2004, 5, 1));
        s.setAddress("Nairobi");

        assertTrue(dao.insert(s));
        assertTrue(s.getId() > 0);
        assertFalse(dao.insert(s), "duplicate student_id must be rejected");
        assertTrue(dao.exists("IT-2024-001"));

        Student loaded = dao.findById(s.getId());
        assertEquals("Alice Wanjiru", loaded.getFullName());
        assertEquals("Applied Sciences", loaded.getFaculty());
        assertEquals("Computer Science", loaded.getDepartment());
        assertEquals("BSc Computer Science", loaded.getProgram());
        assertEquals(1, dao.search("wanjiru").size());
        assertEquals(1, dao.search("IT-2024").size());
        assertEquals(1, dao.search("Applied Sciences").size());

        s.setPhone("0733-111111");
        assertTrue(dao.update(s));
        assertEquals("0733-111111", dao.findById(s.getId()).getPhone());

        assertTrue(dao.delete(s.getId()));
        assertNull(dao.findById(s.getId()));
    }

    @Test
    void attendanceFiltersByFacultyDepartmentProgramCourse() throws Exception {
        StudentDAO sdao = new StudentDAO();
        Student s = new Student();
        s.setStudentId("IT-2024-007");
        s.setFullName("Grace Mwangi");
        s.setFaculty("Applied Sciences");
        s.setDepartment("Computer Science");
        s.setProgram("BSc Software Engineering");
        s.setCourse("Software Engineering");
        assertTrue(sdao.insert(s));

        AttendanceDAO dao = new AttendanceDAO();
        LocalDate today = LocalDate.now();
        Attendance a = new Attendance();
        a.setStudentId("IT-2024-007");
        a.setCourse("Software Engineering");
        a.setFaculty("Applied Sciences");
        a.setDepartment("Computer Science");
        a.setProgram("BSc Software Engineering");
        a.setDate(today);
        a.setStatus("LATE");
        a.setTimeIn(LocalTime.of(9, 30));
        a.setMethod("MANUAL");
        dao.markSingle(a);

        assertEquals(1, dao.findByFilters("Applied Sciences", "", "", "", today, today, "").size());
        assertEquals(1, dao.findByFilters("", "Computer Science", "", "", today, today, "").size());
        assertEquals(1, dao.findByFilters("", "", "BSc Software Engineering", "", today, today, "").size());
        assertEquals(1, dao.findByFilters("Applied Sciences", "Computer Science", "BSc Software Engineering",
                "Software Engineering", today, today, "").size());
        assertEquals(0, dao.findByFilters("Engineering", "", "", "", today, today, "").size(),
                "non-matching faculty must be excluded");
        assertEquals("LATE", dao.findByFilters("Applied Sciences", "", "", "", today, today, "").get(0).getStatus());
        assertEquals("Applied Sciences", dao.findByFilters("Applied Sciences", "", "", "", today, today, "")
                .get(0).getFaculty());

        long[] summary = dao.summary("Applied Sciences", "", "", "", today, today, "");
        assertEquals(1, summary[0], "filtered summary total");
        assertEquals(1, summary[1], "late counts as present for the rate");

        sdao.delete(s.getId());
    }

    @Test
    void attendanceUpsertKeepsOneRecordPerStudentPerDate() throws Exception {
        StudentDAO sdao = new StudentDAO();
        Student s = new Student();
        s.setStudentId("IT-2024-002");
        s.setFullName("Bob Kiptoo");
        s.setCourse("Software Engineering");
        assertTrue(sdao.insert(s));

        AttendanceDAO dao = new AttendanceDAO();
        LocalDate today = LocalDate.now();

        Attendance first = new Attendance();
        first.setStudentId("IT-2024-002");
        first.setCourse("Software Engineering");
        first.setDate(today);
        first.setStatus("PRESENT");
        first.setTimeIn(LocalTime.of(8, 15));
        first.setMethod("MANUAL");
        dao.markSingle(first);

        Attendance second = new Attendance();
        second.setStudentId("IT-2024-002");
        second.setCourse("Software Engineering");
        second.setDate(today);
        second.setStatus("LATE");
        second.setTimeIn(LocalTime.of(9, 5));
        second.setMethod("QR");
        dao.markSingle(second);

        List<Attendance> mine = dao.findByFilters("", today, today, "IT-2024-002");
        assertEquals(1, mine.size(), "second mark must update, not duplicate");
        assertEquals("LATE", mine.get(0).getStatus());
        assertEquals("QR", mine.get(0).getMethod());
        assertEquals("Bob Kiptoo", mine.get(0).getStudentName());

        long[] summary = dao.summary("", today, today, "");
        assertTrue(summary[0] >= 1, "summary total");
        assertEquals(1, dao.presentByCourse(today, today).size());

        sdao.delete(s.getId());
    }

    @Test
    void saveSessionReplacesWholeCourseDay() throws Exception {
        StudentDAO sdao = new StudentDAO();
        for (int i = 1; i <= 3; i++) {
            Student s = new Student();
            s.setStudentId("IT-2024-00" + i);
            s.setFullName("Student " + i);
            s.setCourse("Networks");
            assertTrue(sdao.insert(s));
        }

        AttendanceDAO dao = new AttendanceDAO();
        LocalDate today = LocalDate.now();
        Attendance a1 = attendance("IT-2024-001", "Networks", today, "PRESENT");
        Attendance a2 = attendance("IT-2024-002", "Networks", today, "ABSENT");
        Attendance a3 = attendance("IT-2024-003", "Networks", today, "PRESENT");
        dao.saveSession(List.of(a1, a2, a3));

        assertEquals(3, dao.findByFilters("Networks", today, today, "").size());

        dao.saveSession(List.of(a1, attendance("IT-2024-002", "Networks", today, "PRESENT")));
        List<Attendance> after = dao.findByFilters("Networks", today, today, "");
        assertEquals(2, after.size(), "saveSession must replace the previous session");
        assertTrue(after.stream().noneMatch(x -> "ABSENT".equals(x.getStatus())));

        for (int i = 1; i <= 3; i++) {
            sdao.delete(sdao.findById(sdao.search("IT-2024-00" + i).get(0).getId()).getId());
        }
    }

    private static Attendance attendance(String id, String course, LocalDate date, String status) {
        Attendance a = new Attendance();
        a.setStudentId(id);
        a.setCourse(course);
        a.setDate(date);
        a.setStatus(status);
        a.setTimeIn(LocalTime.of(8, 0));
        a.setMethod("MANUAL");
        return a;
    }
}
