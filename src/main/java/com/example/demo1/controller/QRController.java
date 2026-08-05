package com.example.demo1.controller;

import com.example.demo1.AppPaths;
import com.example.demo1.MainApplication;
import com.example.demo1.db.AttendanceDAO;
import com.example.demo1.db.StudentDAO;
import com.example.demo1.model.Attendance;
import com.example.demo1.model.Student;
import com.example.demo1.util.ImageUtil;
import com.example.demo1.util.LocationService;
import com.example.demo1.util.QRUtil;
import com.example.demo1.util.Toast;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;

import java.awt.image.BufferedImage;
import java.io.File;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;

public class QRController {

    @FXML
    private ComboBox<Student> studentCombo;
    @FXML
    private ImageView qrView;
    @FXML
    private Label qrCaption;
    @FXML
    private Button saveBtn;
    @FXML
    private ImageView scanPreview;
    @FXML
    private Label scanResult;

    private Student current;

    @FXML
    public void initialize() {
        studentCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Student s, boolean empty) {
                super.updateItem(s, empty);
                setText(empty || s == null ? null : s.getStudentId() + " - " + s.getFullName());
            }
        });
        studentCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Student s, boolean empty) {
                super.updateItem(s, empty);
                setText(empty || s == null ? null : s.getStudentId() + " - " + s.getFullName());
            }
        });
        try {
            studentCombo.setItems(javafx.collections.FXCollections.observableArrayList(new StudentDAO().findAll()));
        } catch (SQLException e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Could not load students: " + e.getMessage());
        }
    }

    @FXML
    private void onGenerate() {
        current = studentCombo.getValue();
        if (current == null) {
            Toast.warning(MainApplication.primaryStage, "Select a student first.");
            return;
        }
        try {
            BufferedImage img = QRUtil.generate(QRUtil.payloadFor(current.getStudentId()), 300);
            qrView.setImage(ImageUtil.toFxImage(img));
            qrCaption.setText("QR for " + current.getStudentId() + " - " + current.getFullName());
            saveBtn.setDisable(false);
        } catch (Exception e) {
            Toast.error(MainApplication.primaryStage, "QR generation failed: " + e.getMessage());
        }
    }

    @FXML
    private void onSavePng() {
        if (current == null) {
            return;
        }
        FileChooser fc = new FileChooser();
        fc.setTitle("Save QR code");
        fc.setInitialDirectory(AppPaths.exportsDir().toFile());
        fc.setInitialFileName(current.getStudentId() + "_qr.png");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG image", "*.png"));
        File file = fc.showSaveDialog(MainApplication.primaryStage);
        if (file == null) {
            return;
        }
        try {
            QRUtil.savePng(file.toPath(), QRUtil.payloadFor(current.getStudentId()), 300);
            Toast.success(MainApplication.primaryStage, "QR saved: " + file.getName());
        } catch (Exception e) {
            Toast.error(MainApplication.primaryStage, "Save failed: " + e.getMessage());
        }
    }

    @FXML
    private void onScanImage() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select QR code image");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Images", "*.png", "*.jpg", "*.jpeg", "*.bmp"));
        File file = fc.showOpenDialog(MainApplication.primaryStage);
        if (file == null) {
            return;
        }
        try {
            String payload = QRUtil.decode(file);
            String studentId = QRUtil.studentIdFromPayload(payload);
            Student student = findStudent(studentId);
            if (student == null) {
                throw new Exception("No student found with ID " + studentId);
            }

            Attendance a = new Attendance();
            a.setStudentId(student.getStudentId());
            a.setStudentName(student.getFullName());
            a.setCourse(student.getCourse());
            a.setDate(LocalDate.now());
            a.setStatus("PRESENT");
            a.setTimeIn(LocalTime.now());
            a.setMethod("QR");
            a.setLocation(LocationService.currentLocation());
            new AttendanceDAO().markSingle(a);

            scanPreview.setImage(ImageUtil.loadFromFile(file));
            scanResult.setText("Matched " + student.getFullName() + " - marked PRESENT today (method: QR).");
            Toast.success(MainApplication.primaryStage, "Attendance marked via QR for " + student.getFullName());
        } catch (Exception e) {
            Toast.error(MainApplication.primaryStage, "Scan failed: " + e.getMessage());
        }
    }

    private Student findStudent(String studentId) {
        try {
            return new StudentDAO().search(studentId).stream()
                    .filter(s -> s.getStudentId().equalsIgnoreCase(studentId))
                    .findFirst().orElse(null);
        } catch (SQLException e) {
            return null;
        }
    }
}
