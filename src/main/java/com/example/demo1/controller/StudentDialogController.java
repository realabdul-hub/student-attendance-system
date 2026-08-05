package com.example.demo1.controller;

import com.example.demo1.MainApplication;
import com.example.demo1.db.StudentDAO;
import com.example.demo1.model.Student;
import com.example.demo1.util.ImageUtil;
import com.example.demo1.util.Toast;
import com.example.demo1.util.Validator;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class StudentDialogController {

    private static final List<String> COMMON_COURSES = List.of(
            "Computer Science", "Software Engineering", "Information Technology",
            "Business Administration", "Mathematics", "Physics", "Mechanical Engineering",
            "Electrical Engineering");

    @FXML
    private TextField studentIdField;
    @FXML
    private TextField nameField;
    @FXML
    private TextField emailField;
    @FXML
    private TextField phoneField;
    @FXML
    private TextField addressField;
    @FXML
    private ComboBox<String> courseCombo;
    @FXML
    private ComboBox<String> yearCombo;
    @FXML
    private ComboBox<String> genderCombo;
    @FXML
    private DatePicker dobPicker;
    @FXML
    private ImageView photoView;

    private Student existing;
    private String photoPath;

    @FXML
    public void initialize() {
        yearCombo.getItems().setAll("Year 1", "Year 2", "Year 3", "Year 4");
        genderCombo.getItems().setAll("Male", "Female", "Other");
        List<String> courses = new ArrayList<>(COMMON_COURSES);
        try {
            for (String c : new StudentDAO().distinctCourses()) {
                if (!courses.contains(c)) {
                    courses.add(c);
                }
            }
        } catch (SQLException ignored) {
            // keep defaults
        }
        courseCombo.getItems().setAll(courses);
    }

    public void setExisting(Student student) {
        this.existing = student;
        if (student == null) {
            refreshPhoto();
            return;
        }
        studentIdField.setText(student.getStudentId());
        nameField.setText(student.getFullName());
        emailField.setText(student.getEmail());
        phoneField.setText(student.getPhone());
        courseCombo.setValue(student.getCourse());
        yearCombo.setValue(student.getYearLevel());
        genderCombo.setValue(student.getGender());
        dobPicker.setValue(student.getDob());
        addressField.setText(student.getAddress());
        photoPath = student.getPhotoPath();
        refreshPhoto();
    }

    public boolean validate() {
        boolean ok = true;
        ok &= Validator.required(studentIdField, "Student ID is required");
        ok &= Validator.required(nameField, "Full name is required");
        if (emailField.getText() != null && !emailField.getText().trim().isEmpty()) {
            ok &= Validator.email(emailField);
        }
        if (phoneField.getText() != null && !phoneField.getText().trim().isEmpty()) {
            ok &= Validator.phone(phoneField);
        }
        return ok;
    }

    public Student buildStudent() {
        Student s = existing == null ? new Student() : existing;
        s.setStudentId(studentIdField.getText().trim());
        s.setFullName(nameField.getText().trim());
        s.setEmail(emailField.getText().trim());
        s.setPhone(phoneField.getText().trim());
        s.setCourse(comboText(courseCombo));
        s.setYearLevel(yearCombo.getValue());
        s.setGender(genderCombo.getValue());
        s.setDob(dobPicker.getValue());
        s.setAddress(addressField.getText().trim());
        s.setPhotoPath(photoPath);
        return s;
    }

    @FXML
    private void onUploadPhoto() {
        FileChooser fc = new FileChooser();
        fc.setTitle("Select student photo");
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(
                "Images", "*.png", "*.jpg", "*.jpeg", "*.gif", "*.bmp"));
        File file = fc.showOpenDialog(window());
        if (file == null) {
            return;
        }
        try {
            photoPath = ImageUtil.storePhoto(file);
            refreshPhoto();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.error(window(), "Could not save photo: " + e.getMessage());
        }
    }

    @FXML
    private void onCapture() {
        String label = nameField.getText() == null ? "S" : nameField.getText();
        try {
            photoPath = ImageUtil.capturePhoto(label);
            refreshPhoto();
            Toast.info(window(), "Camera capture simulated (no webcam needed).");
        } catch (IOException e) {
            e.printStackTrace();
            Toast.error(window(), "Capture failed: " + e.getMessage());
        }
    }

    @FXML
    private void onRemovePhoto() {
        photoPath = null;
        refreshPhoto();
    }

    private void refreshPhoto() {
        photoView.setImage(ImageUtil.loadStored(photoPath));
    }

    private String comboText(ComboBox<String> combo) {
        String editor = combo.isEditable() && combo.getEditor() != null ? combo.getEditor().getText() : null;
        if (editor != null && !editor.trim().isEmpty()) {
            return editor.trim();
        }
        return combo.getValue();
    }

    private Window window() {
        return photoView.getScene() == null ? MainApplication.primaryStage : photoView.getScene().getWindow();
    }
}
