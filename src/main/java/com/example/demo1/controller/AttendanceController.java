package com.example.demo1.controller;

import com.example.demo1.MainApplication;
import com.example.demo1.db.AttendanceDAO;
import com.example.demo1.db.StudentDAO;
import com.example.demo1.model.Attendance;
import com.example.demo1.model.Student;
import com.example.demo1.util.FingerprintDialog;
import com.example.demo1.util.ImageUtil;
import com.example.demo1.util.LocationService;
import com.example.demo1.util.QRUtil;
import com.example.demo1.util.Toast;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;

import java.io.File;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AttendanceController {

    @FXML
    private ComboBox<String> facultyCombo;
    @FXML
    private ComboBox<String> departmentCombo;
    @FXML
    private ComboBox<String> programCombo;
    @FXML
    private ComboBox<String> courseCombo;
    @FXML
    private DatePicker datePicker;
    @FXML
    private TextField locationField;
    @FXML
    private Label methodLabel;
    @FXML
    private Label rosterStatusLabel;
    @FXML
    private Label progressLabel;
    @FXML
    private Label nameLabel;
    @FXML
    private Label idLabel;
    @FXML
    private Label detailLabel;
    @FXML
    private Label currentStatusLabel;
    @FXML
    private ImageView photoView;
    @FXML
    private ListView<Attendance> rosterList;

    private final ObservableList<Attendance> rows = FXCollections.observableArrayList();
    private final Map<String, String> photos = new HashMap<>();
    private int currentIndex = 0;

    @FXML
    public void initialize() {
        datePicker.setValue(LocalDate.now());
        try {
            StudentDAO dao = new StudentDAO();
            facultyCombo.getItems().setAll(dao.distinctFaculties());
            departmentCombo.getItems().setAll(dao.distinctDepartments());
            programCombo.getItems().setAll(dao.distinctPrograms());
            courseCombo.getItems().setAll(dao.distinctCourses());
        } catch (SQLException e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Could not load filters: " + e.getMessage());
        }
        rosterList.setItems(rows);
        rosterList.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Attendance a, boolean empty) {
                super.updateItem(a, empty);
                if (empty || a == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }
                setText(statusGlyph(a.getStatus()) + "  " + a.getStudentName() + "  (" + a.getStudentId() + ")");
                setStyle(styleForStatus(a.getStatus()));
            }
        });
        rosterList.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> {
            if (newV != null) {
                currentIndex = rows.indexOf(newV);
                showCurrent();
            }
        });
        locationField.setText(LocationService.currentLocation());
        methodLabel.setText("Manual marking");
    }

    @FXML
    private void onLoad() {
        String faculty = comboValue(facultyCombo);
        String department = comboValue(departmentCombo);
        String program = comboValue(programCombo);
        String course = courseCombo.getValue();
        LocalDate date = datePicker.getValue();
        if (course == null || course.trim().isEmpty()) {
            Toast.warning(MainApplication.primaryStage, "Select a course first.");
            return;
        }
        if (date == null) {
            Toast.warning(MainApplication.primaryStage, "Select a date first.");
            return;
        }
        try {
            StudentDAO studentDAO = new StudentDAO();
            AttendanceDAO attendanceDAO = new AttendanceDAO();
            rows.clear();
            photos.clear();
            List<Student> students = studentDAO.findAll();
            for (Student s : students) {
                photos.put(s.getStudentId(), s.getPhotoPath());
                if (!course.equalsIgnoreCase(s.getCourse())) {
                    continue;
                }
                if (!faculty.isEmpty() && !faculty.equalsIgnoreCase(s.getFaculty())) {
                    continue;
                }
                if (!department.isEmpty() && !department.equalsIgnoreCase(s.getDepartment())) {
                    continue;
                }
                if (!program.isEmpty() && !program.equalsIgnoreCase(s.getProgram())) {
                    continue;
                }
                Attendance a = new Attendance();
                a.setStudentId(s.getStudentId());
                a.setStudentName(s.getFullName());
                a.setCourse(course);
                a.setFaculty(s.getFaculty());
                a.setDepartment(s.getDepartment());
                a.setProgram(s.getProgram());
                a.setDate(date);
                a.setStatus("UNMARKED");
                a.setMethod("MANUAL");
                a.setLocation(locationField.getText());
                Attendance existing = attendanceDAO.findStudentOnDate(s.getStudentId(), date);
                if (existing != null) {
                    a.setStatus(existing.getStatus());
                    a.setTimeIn(existing.getTimeIn());
                    a.setMethod(existing.getMethod());
                    a.setLocation(existing.getLocation());
                }
                rows.add(a);
            }
            rosterStatusLabel.setText(rows.size() + " student" + (rows.size() == 1 ? "" : "s") + " loaded for "
                    + course + " on " + date);
            currentIndex = 0;
            refreshRoster();
            if (rows.isEmpty()) {
                clearCurrent();
                progressLabel.setText("No students to mark");
                Toast.warning(MainApplication.primaryStage,
                        "No students found for these filters. Add students first.");
            } else {
                showCurrent();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Could not load attendance: " + e.getMessage());
        }
    }

    @FXML
    private void onPresent() {
        mark("PRESENT");
    }

    @FXML
    private void onAbsent() {
        mark("ABSENT");
    }

    @FXML
    private void onLate() {
        mark("LATE");
    }

    private void mark(String status) {
        Attendance a = current();
        if (a == null) {
            Toast.warning(MainApplication.primaryStage, "Load students first.");
            return;
        }
        a.setStatus(status);
        a.setTimeIn(LocalTime.now());
        a.setMethod("MANUAL");
        a.setLocation(locationField.getText());
        refreshRoster();
        if (currentIndex < rows.size() - 1) {
            currentIndex++;
        }
        showCurrent();
    }

    @FXML
    private void onPrev() {
        if (rows.isEmpty()) {
            return;
        }
        currentIndex = Math.max(0, currentIndex - 1);
        showCurrent();
    }

    @FXML
    private void onNext() {
        if (rows.isEmpty()) {
            return;
        }
        currentIndex = Math.min(rows.size() - 1, currentIndex + 1);
        showCurrent();
    }

    @FXML
    private void onSave() {
        if (rows.isEmpty()) {
            Toast.warning(MainApplication.primaryStage, "Nothing to save - load students first.");
            return;
        }
        long marked = rows.stream().filter(a -> a.getStatus() != null
                && !a.getStatus().equals("UNMARKED")).count();
        try {
            List<Attendance> toSave = new ArrayList<>();
            for (Attendance a : rows) {
                if (a.getStatus() != null && !a.getStatus().equals("UNMARKED")) {
                    toSave.add(a);
                }
            }
            if (toSave.isEmpty()) {
                Toast.warning(MainApplication.primaryStage, "Nothing marked yet - click PRESENT / ABSENT / LATE for each student.");
                return;
            }
            new AttendanceDAO().saveSession(toSave);
            Toast.success(MainApplication.primaryStage, "Attendance saved (" + toSave.size() + " students).");
        } catch (SQLException e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Save failed: " + e.getMessage());
        }
    }

    @FXML
    private void onAllPresent() {
        for (Attendance a : rows) {
            a.setStatus("PRESENT");
        }
        refreshRoster();
        showCurrent();
    }

    @FXML
    private void onAllAbsent() {
        for (Attendance a : rows) {
            a.setStatus("ABSENT");
        }
        refreshRoster();
        showCurrent();
    }

    @FXML
    private void onGps() {
        locationField.setText(LocationService.currentLocationWithTime());
        Toast.info(MainApplication.primaryStage, "Location captured (simulated GPS).");
    }

    @FXML
    private void onScanQr() {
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
                Toast.error(MainApplication.primaryStage, "Unknown student ID: " + studentId);
                return;
            }
            Attendance a = rows.stream()
                    .filter(r -> r.getStudentId().equalsIgnoreCase(student.getStudentId()))
                    .findFirst().orElse(null);
            if (a == null) {
                a = new Attendance();
                a.setStudentId(student.getStudentId());
                a.setStudentName(student.getFullName());
                a.setCourse(courseCombo.getValue() == null ? student.getCourse() : courseCombo.getValue());
                a.setFaculty(student.getFaculty());
                a.setDepartment(student.getDepartment());
                a.setProgram(student.getProgram());
                a.setDate(datePicker.getValue() == null ? LocalDate.now() : datePicker.getValue());
                a.setLocation(locationField.getText());
                rows.add(a);
            }
            a.setStatus("PRESENT");
            a.setTimeIn(LocalTime.now());
            a.setMethod("QR");
            a.setLocation(locationField.getText());
            refreshRoster();
            methodLabel.setText("Method: QR");
            Toast.success(MainApplication.primaryStage, "QR matched: " + student.getFullName());
        } catch (Exception e) {
            Toast.error(MainApplication.primaryStage, "Could not read QR: " + e.getMessage());
        }
    }

    @FXML
    private void onFingerprint() {
        Attendance a = current();
        if (a == null) {
            Toast.warning(MainApplication.primaryStage, "Load students first, then scan.");
            return;
        }
        if (!MainApplication.settings.isFingerprintEnabled()) {
            Toast.warning(MainApplication.primaryStage,
                    "Fingerprint is disabled in Settings. Enable it first.");
            return;
        }
        FingerprintDialog.show(MainApplication.primaryStage,
                "Hold to scan fingerprint for " + a.getStudentName(), () -> {
                    a.setStatus("PRESENT");
                    a.setTimeIn(LocalTime.now());
                    a.setMethod("FINGERPRINT");
                    a.setLocation(locationField.getText());
                    refreshRoster();
                    methodLabel.setText("Method: FINGERPRINT");
                    Toast.success(MainApplication.primaryStage,
                            "Fingerprint verified for " + a.getStudentName());
                });
    }

    private Attendance current() {
        if (rows.isEmpty() || currentIndex < 0 || currentIndex >= rows.size()) {
            return null;
        }
        return rows.get(currentIndex);
    }

    private void showCurrent() {
        Attendance a = current();
        if (a == null) {
            clearCurrent();
            return;
        }
        nameLabel.setText(a.getStudentName());
        idLabel.setText(a.getStudentId());
        detailLabel.setText(nvl(a.getCourse()) + "  |  " + nvl(a.getFaculty())
                + "  |  " + nvl(a.getDepartment()) + "  |  " + nvl(a.getProgram()));
        String status = a.getStatus() == null ? "UNMARKED" : a.getStatus();
        currentStatusLabel.setText("Status: " + status);
        currentStatusLabel.setStyle(styleForStatus(status));
        progressLabel.setText("Student " + (currentIndex + 1) + " of " + rows.size());
        rosterList.getSelectionModel().select(currentIndex);
        rosterList.scrollTo(currentIndex);
        photoView.setImage(ImageUtil.loadStored(photos.get(a.getStudentId())));
    }

    private void clearCurrent() {
        nameLabel.setText("No student selected");
        idLabel.setText("");
        detailLabel.setText("");
        currentStatusLabel.setText("Status: -");
        currentStatusLabel.setStyle("");
        progressLabel.setText("Load a course first");
        photoView.setImage(ImageUtil.loadStored(null));
    }

    private void refreshRoster() {
        rosterList.refresh();
        if (rows.isEmpty()) {
            rosterStatusLabel.setText("0 students loaded");
        }
    }

    private static String statusGlyph(String status) {
        if (status == null) {
            return "[ ]";
        }
        return switch (status) {
            case "PRESENT" -> "[P]";
            case "ABSENT" -> "[A]";
            case "LATE" -> "[L]";
            default -> "[ ]";
        };
    }

    private static String styleForStatus(String status) {
        if (status == null) {
            return "";
        }
        return switch (status) {
            case "PRESENT" -> "-fx-text-fill: #16a34a; -fx-font-weight: bold;";
            case "ABSENT" -> "-fx-text-fill: #dc2626; -fx-font-weight: bold;";
            case "LATE" -> "-fx-text-fill: #d97706; -fx-font-weight: bold;";
            default -> "-fx-text-fill: #64748b;";
        };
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

    private static String comboValue(ComboBox<String> combo) {
        String value = combo.getValue();
        return value == null ? "" : value.trim();
    }

    private static String nvl(String s) {
        return s == null || s.isEmpty() ? "-" : s;
    }
}
