package com.example.demo1.controller;

import com.example.demo1.AppPaths;
import com.example.demo1.MainApplication;
import com.example.demo1.db.AttendanceDAO;
import com.example.demo1.db.DBConnection;
import com.example.demo1.db.StudentDAO;
import com.example.demo1.db.UserDAO;
import com.example.demo1.model.Attendance;
import com.example.demo1.model.Student;
import com.example.demo1.model.User;
import com.example.demo1.util.BackupUtil;
import com.example.demo1.util.DateUtil;
import com.example.demo1.util.Toast;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.stage.FileChooser;

import java.io.File;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public class BackupController {

    @FXML
    private Label lastBackup;
    @FXML
    private Label dataDirLabel;
    @FXML
    private Label countsLabel;

    @FXML
    public void initialize() {
        dataDirLabel.setText(AppPaths.appDir().toAbsolutePath().toString());
        updateCounts();
    }

    @FXML
    private void onBackup() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Save backup");
        fc.setInitialDirectory(AppPaths.backupsDir().toFile());
        fc.setInitialFileName("attendance_backup_" + LocalDate.now() + ".json");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON backup", "*.json"));
        File file = fc.showSaveDialog(MainApplication.primaryStage);
        if (file == null) {
            return;
        }
        try {
            List<Student> students = new StudentDAO().findAll();
            List<Attendance> attendance = new AttendanceDAO().findByFilters(null, null, null, "");
            List<User> users = new UserDAO().findAll();
            BackupUtil.exportBackup(file, BackupUtil.fromModels(students, attendance, users));
            lastBackup.setText("Last backup: " + file.getAbsolutePath());
            Toast.success(MainApplication.primaryStage,
                    "Backup saved (" + students.size() + " students, " + attendance.size() + " attendance records).");
        } catch (Exception e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Backup failed: " + e.getMessage());
        }
    }

    @FXML
    private void onRestore() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Open backup file");
        fc.setInitialDirectory(AppPaths.backupsDir().toFile());
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON backup", "*.json"));
        File file = fc.showOpenDialog(MainApplication.primaryStage);
        if (file == null) {
            return;
        }
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.initOwner(MainApplication.primaryStage);
        alert.setTitle("Restore Backup");
        alert.setHeaderText("Restore will replace all current data");
        alert.setContentText("All students, attendance records and users will be cleared, then the backup "
                + "will be restored. This cannot be undone. Continue?");
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isEmpty() || result.get() != ButtonType.OK) {
            return;
        }
        try {
            BackupUtil.BackupData data = BackupUtil.importBackup(file);
            restore(data);
            updateCounts();
            Toast.success(MainApplication.primaryStage, "Backup restored from " + file.getName());
        } catch (Exception e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Restore failed: " + e.getMessage());
        }
    }

    private void restore(BackupUtil.BackupData data) throws SQLException {
        try (Connection c = DBConnection.getConnection(); Statement st = c.createStatement()) {
            st.executeUpdate("DELETE FROM attendance");
            st.executeUpdate("DELETE FROM students");
            st.executeUpdate("DELETE FROM users");
        }

        if (data.users != null) {
            UserDAO userDAO = new UserDAO();
            for (BackupUtil.BackupUser u : data.users) {
                if (u.username == null || u.username.trim().isEmpty()) {
                    continue;
                }
                try {
                    userDAO.createUser(u.username.trim(), u.fullName == null ? u.username : u.fullName,
                            "admin123", u.role == null ? "ADMIN" : u.role);
                } catch (SQLException ignored) {
                    // duplicate username
                }
            }
        }

        if (data.students != null) {
            StudentDAO dao = new StudentDAO();
            for (BackupUtil.BackupStudent b : data.students) {
                if (b.studentId == null || b.studentId.trim().isEmpty()) {
                    continue;
                }
                Student s = new Student();
                s.setStudentId(b.studentId.trim());
                s.setFullName(b.fullName == null ? b.studentId : b.fullName);
                s.setEmail(b.email);
                s.setPhone(b.phone);
                s.setCourse(b.course);
                s.setYearLevel(b.yearLevel);
                s.setGender(b.gender);
                s.setDob(DateUtil.parse(b.dob));
                s.setAddress(b.address);
                s.setPhotoPath(b.photoPath);
                try {
                    dao.insert(s);
                } catch (SQLException ignored) {
                    // duplicate student id
                }
            }
        }

        if (data.attendance != null) {
            AttendanceDAO dao = new AttendanceDAO();
            for (BackupUtil.BackupAttendance b : data.attendance) {
                if (b.studentId == null || b.studentId.trim().isEmpty()) {
                    continue;
                }
                LocalDate date = DateUtil.parse(b.date);
                if (date == null) {
                    continue;
                }
                Attendance a = new Attendance();
                a.setStudentId(b.studentId.trim());
                a.setCourse(b.course == null ? "" : b.course);
                a.setDate(date);
                a.setStatus(b.status == null ? "PRESENT" : b.status);
                a.setTimeIn(b.timeIn == null ? null : LocalTime.parse(b.timeIn.trim()));
                a.setMethod(b.method);
                a.setLocation(b.location);
                try {
                    dao.markSingle(a);
                } catch (SQLException ignored) {
                    // duplicate key
                }
            }
        }
    }

    private void updateCounts() {
        try {
            int students = new StudentDAO().count();
            long[] summary = new AttendanceDAO().summary(null, null, null, "");
            int users = new UserDAO().count();
            countsLabel.setText("Students: " + students
                    + "\nAttendance records: " + summary[0]
                    + "\nUsers: " + users);
        } catch (SQLException e) {
            countsLabel.setText("Counts unavailable (database not connected)");
        }
    }
}
