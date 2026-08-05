package com.example.demo1.util;

import com.example.demo1.model.Attendance;
import com.example.demo1.model.Student;
import com.example.demo1.model.User;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public final class BackupUtil {

    private BackupUtil() {
    }

    public static final class BackupData {
        public List<BackupStudent> students = new ArrayList<>();
        public List<BackupAttendance> attendance = new ArrayList<>();
        public List<BackupUser> users = new ArrayList<>();
    }

    public static final class BackupStudent {
        public String studentId, fullName, email, phone, course, yearLevel, gender, dob, address, photoPath;
    }

    public static final class BackupAttendance {
        public String studentId, course, date, status, timeIn, method, location;
    }

    public static final class BackupUser {
        public String username, fullName, role;
    }

    public static File exportBackup(File target, BackupData data) throws IOException {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Files.writeString(target.toPath(), gson.toJson(data), StandardCharsets.UTF_8);
        return target;
    }

    public static BackupData importBackup(File source) throws IOException {
        Gson gson = new GsonBuilder().create();
        String json = Files.readString(source.toPath(), StandardCharsets.UTF_8);
        BackupData data = gson.fromJson(json, BackupData.class);
        return data == null ? new BackupData() : data;
    }

    public static BackupData fromModels(List<Student> students, List<Attendance> attendance, List<User> users) {
        BackupData data = new BackupData();
        for (Student s : students) {
            BackupStudent b = new BackupStudent();
            b.studentId = s.getStudentId();
            b.fullName = s.getFullName();
            b.email = s.getEmail();
            b.phone = s.getPhone();
            b.course = s.getCourse();
            b.yearLevel = s.getYearLevel();
            b.gender = s.getGender();
            b.dob = DateUtil.format(s.getDob());
            b.address = s.getAddress();
            b.photoPath = s.getPhotoPath();
            data.students.add(b);
        }
        for (Attendance a : attendance) {
            BackupAttendance b = new BackupAttendance();
            b.studentId = a.getStudentId();
            b.course = a.getCourse();
            b.date = String.valueOf(a.getDate());
            b.status = a.getStatus();
            b.timeIn = a.getTimeIn() == null ? null : String.valueOf(a.getTimeIn());
            b.method = a.getMethod();
            b.location = a.getLocation();
            data.attendance.add(b);
        }
        for (User u : users) {
            BackupUser b = new BackupUser();
            b.username = u.getUsername();
            b.fullName = u.getFullName();
            b.role = u.getRole();
            data.users.add(b);
        }
        return data;
    }
}
