package com.example.demo1.util;

import com.example.demo1.model.Attendance;
import com.example.demo1.model.Student;
import com.example.demo1.model.User;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BackupUtilTest {

    @Test
    void exportAndImportRoundTrip() throws Exception {
        Student s = new Student();
        s.setStudentId("IT-2024-009");
        s.setFullName("Grace Moraa");
        s.setEmail("grace@example.com");
        s.setCourse("Data Science");
        s.setYearLevel("Year 1");
        s.setDob(LocalDate.of(2005, 3, 20));
        s.setPhotoPath("photos/g.jpg");

        Attendance a = new Attendance();
        a.setStudentId("IT-2024-009");
        a.setCourse("Data Science");
        a.setDate(LocalDate.of(2026, 8, 5));
        a.setStatus("PRESENT");
        a.setTimeIn(LocalTime.of(8, 10));
        a.setMethod("QR");
        a.setLocation("Campus Lab A");

        User u = new User();
        u.setUsername("teacher1");
        u.setFullName("Teacher One");
        u.setRole("TEACHER");

        Path dir = Files.createTempDirectory("backup-test");
        File file = BackupUtil.exportBackup(dir.resolve("backup.json").toFile(),
                BackupUtil.fromModels(List.of(s), List.of(a), List.of(u)));

        assertNotNull(file);
        assertTrue(Files.size(file.toPath()) > 50);

        BackupUtil.BackupData restored = BackupUtil.importBackup(file);
        assertEquals(1, restored.students.size());
        assertEquals("Grace Moraa", restored.students.get(0).fullName);
        assertEquals("PRESENT", restored.attendance.get(0).status);
        assertEquals("teacher1", restored.users.get(0).username);
        assertEquals("2026-08-05", restored.attendance.get(0).date);
    }

    @Test
    void importOfEmptyJsonYieldsEmptyData() throws Exception {
        Path dir = Files.createTempDirectory("backup-empty");
        Path file = dir.resolve("empty.json");
        Files.writeString(file, "{}");
        BackupUtil.BackupData data = BackupUtil.importBackup(file.toFile());
        assertEquals(0, data.students.size());
        assertEquals(0, data.attendance.size());
        assertEquals(0, data.users.size());
    }
}
