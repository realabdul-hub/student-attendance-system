package com.example.demo1.controller;

import com.example.demo1.MainApplication;
import com.example.demo1.db.AttendanceDAO;
import com.example.demo1.db.StudentDAO;
import com.example.demo1.model.Attendance;
import com.example.demo1.model.Student;
import com.example.demo1.util.FingerprintDialog;
import com.example.demo1.util.LocationService;
import com.example.demo1.util.QRUtil;
import com.example.demo1.util.Toast;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.FileChooser;
import javafx.util.Callback;

import java.io.File;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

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
    private Label statusLabel;
    @FXML
    private TableView<Attendance> table;
    @FXML
    private TableColumn<Attendance, String> colStudentId;
    @FXML
    private TableColumn<Attendance, String> colName;
    @FXML
    private TableColumn<Attendance, String> colStatus;
    @FXML
    private TableColumn<Attendance, String> colTime;
    @FXML
    private TableColumn<Attendance, String> colMethod;

    private final ObservableList<Attendance> rows = FXCollections.observableArrayList();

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
        colStudentId.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        colName.setCellValueFactory(new PropertyValueFactory<>("studentName"));
        colMethod.setCellValueFactory(new PropertyValueFactory<>("method"));
        colTime.setCellValueFactory(new PropertyValueFactory<>("timeIn"));
        colTime.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item);
            }
        });
        colStatus.setCellFactory(statusCellFactory());
        table.setItems(rows);
        locationField.setText(LocationService.currentLocation());
        methodLabel.setText("Method: MANUAL");
    }

    private Callback<TableColumn<Attendance, String>, TableCell<Attendance, String>> statusCellFactory() {
        return col -> new TableCell<>() {
            private final ComboBox<String> combo =
                    new ComboBox<>(FXCollections.observableArrayList("PRESENT", "ABSENT", "LATE"));

            {
                combo.setMaxWidth(Double.MAX_VALUE);
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                Attendance a = rowItem();
                if (empty || a == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                combo.setValue(a.getStatus() == null ? "PRESENT" : a.getStatus());
                combo.valueProperty().addListener((obs, oldV, newV) -> {
                    if (newV != null) {
                        a.setStatus(newV);
                    }
                });
                setGraphic(combo);
                setText(null);
            }

            private Attendance rowItem() {
                TableRow<Attendance> row = getTableRow();
                return row == null ? null : row.getItem();
            }
        };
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
            List<Student> students = studentDAO.findAll();
            int loaded = 0;
            for (Student s : students) {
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
                a.setStatus("PRESENT");
                a.setTimeIn(LocalTime.now());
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
                loaded++;
            }
            statusLabel.setText(loaded + " student" + (loaded == 1 ? "" : "s") + " loaded for " + course
                    + " on " + date);
            if (loaded == 0) {
                Toast.warning(MainApplication.primaryStage,
                        "No students found for these filters. Add students first.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Could not load attendance: " + e.getMessage());
        }
    }

    @FXML
    private void onSave() {
        if (rows.isEmpty()) {
            Toast.warning(MainApplication.primaryStage, "Nothing to save - load students first.");
            return;
        }
        try {
            new AttendanceDAO().saveSession(new ArrayList<>(rows));
            Toast.success(MainApplication.primaryStage, "Attendance saved (" + rows.size() + " records).");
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
        table.refresh();
    }

    @FXML
    private void onAllAbsent() {
        for (Attendance a : rows) {
            a.setStatus("ABSENT");
        }
        table.refresh();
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
            table.refresh();
            methodLabel.setText("Method: QR");
            Toast.success(MainApplication.primaryStage, "QR matched: " + student.getFullName());
        } catch (Exception e) {
            Toast.error(MainApplication.primaryStage, "Could not read QR: " + e.getMessage());
        }
    }

    @FXML
    private void onFingerprint() {
        Attendance selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Toast.warning(MainApplication.primaryStage, "Select a student row first, then scan.");
            return;
        }
        FingerprintDialog.show(MainApplication.primaryStage,
                "Scan fingerprint to mark " + selected.getStudentName(), () -> {
                    selected.setStatus("PRESENT");
                    selected.setTimeIn(LocalTime.now());
                    selected.setMethod("FINGERPRINT");
                    selected.setLocation(locationField.getText());
                    table.refresh();
                    methodLabel.setText("Method: FINGERPRINT");
                    Toast.success(MainApplication.primaryStage,
                            "Fingerprint verified for " + selected.getStudentName());
                });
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
}
