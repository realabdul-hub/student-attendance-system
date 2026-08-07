package com.example.demo1.controller;

import com.example.demo1.MainApplication;
import com.example.demo1.db.AttendanceDAO;
import com.example.demo1.db.StudentDAO;
import com.example.demo1.model.Attendance;
import com.example.demo1.model.Student;
import com.example.demo1.util.ImageUtil;
import com.example.demo1.util.LocationService;
import com.example.demo1.util.QRDialog;
import com.example.demo1.util.Toast;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.image.ImageView;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StudentsController {

    private static final List<String> COMMON_COURSES = List.of(
            "Computer Science", "Software Engineering", "Information Technology",
            "Business Administration", "Mathematics", "Physics", "Mechanical Engineering",
            "Electrical Engineering");

    @FXML
    private TextField searchField;
    @FXML
    private TableView<Student> table;
    @FXML
    private TableColumn<Student, String> colPhoto;
    @FXML
    private TableColumn<Student, String> colStudentId;
    @FXML
    private TableColumn<Student, String> colName;
    @FXML
    private TableColumn<Student, String> colFaculty;
    @FXML
    private TableColumn<Student, String> colDepartment;
    @FXML
    private TableColumn<Student, String> colProgram;
    @FXML
    private TableColumn<Student, String> colCourse;
    @FXML
    private TableColumn<Student, String> colYear;
    @FXML
    private TableColumn<Student, String> colEmail;
    @FXML
    private TableColumn<Student, String> colPhone;
    @FXML
    private Label statusLabel;
    @FXML
    private DatePicker attendanceDatePicker;
    @FXML
    private ComboBox<String> attendanceCourseCombo;
    @FXML
    private Label markStudentLabel;
    @FXML
    private Label attendanceStatusLabel;

    private final ObservableList<Student> items = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        colStudentId.setCellValueFactory(new PropertyValueFactory<>("studentId"));
        colName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colFaculty.setCellValueFactory(new PropertyValueFactory<>("faculty"));
        colDepartment.setCellValueFactory(new PropertyValueFactory<>("department"));
        colProgram.setCellValueFactory(new PropertyValueFactory<>("program"));
        colCourse.setCellValueFactory(new PropertyValueFactory<>("course"));
        colYear.setCellValueFactory(new PropertyValueFactory<>("yearLevel"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colPhone.setCellValueFactory(new PropertyValueFactory<>("phone"));
        colPhoto.setCellValueFactory(new PropertyValueFactory<>("photoPath"));
        colPhoto.setCellFactory(col -> new TableCell<>() {
            private final ImageView view = new ImageView();

            {
                view.setFitWidth(44);
                view.setFitHeight(44);
                view.setPreserveRatio(true);
            }

            @Override
            protected void updateItem(String path, boolean empty) {
                super.updateItem(path, empty);
                if (empty || path == null) {
                    setGraphic(null);
                    return;
                }
                view.setImage(ImageUtil.loadStored(path));
                setGraphic(view);
            }
        });
        table.setItems(items);
        attendanceDatePicker.setValue(LocalDate.now());
        populateCourses();
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldV, newV) -> onStudentSelected(newV));
        attendanceDatePicker.valueProperty().addListener((obs, oldV, newV) -> refreshAttendanceStatus());
        loadAll();
    }

    private void populateCourses() {
        List<String> courses = new ArrayList<>(COMMON_COURSES);
        try {
            for (String value : new StudentDAO().distinctCourses()) {
                if (!courses.contains(value)) {
                    courses.add(value);
                }
            }
        } catch (SQLException ignored) {
            // keep defaults
        }
        attendanceCourseCombo.getItems().setAll(courses);
    }

    private void onStudentSelected(Student student) {
        if (student == null) {
            markStudentLabel.setText("No student selected");
            attendanceStatusLabel.setText("Select a student in the table to mark attendance here.");
            return;
        }
        markStudentLabel.setText(student.getFullName());
        attendanceCourseCombo.setValue(student.getCourse());
        refreshAttendanceStatus();
    }

    private void refreshAttendanceStatus() {
        Student s = table.getSelectionModel().getSelectedItem();
        if (s == null) {
            return;
        }
        LocalDate date = attendanceDatePicker.getValue() == null ? LocalDate.now() : attendanceDatePicker.getValue();
        try {
            Attendance a = new AttendanceDAO().findStudentOnDate(s.getStudentId(), date);
            if (a == null) {
                attendanceStatusLabel.setText("Not marked for " + date
                        + " yet - press PRESENT / ABSENT / LATE.");
            } else {
                attendanceStatusLabel.setText("Already marked: " + a.getStatus()
                        + (a.getTimeIn() == null ? "" : " at " + a.getTimeIn())
                        + " (" + (a.getMethod() == null ? "MANUAL" : a.getMethod()) + "). Press a button to change it.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            attendanceStatusLabel.setText("Could not read attendance: " + e.getMessage());
        }
    }

    @FXML
    private void onMarkPresent() {
        mark("PRESENT");
    }

    @FXML
    private void onMarkAbsent() {
        mark("ABSENT");
    }

    @FXML
    private void onMarkLate() {
        mark("LATE");
    }

    private void mark(String status) {
        Student s = table.getSelectionModel().getSelectedItem();
        if (s == null) {
            Toast.warning(MainApplication.primaryStage, "Select a student first.");
            return;
        }
        LocalDate date = attendanceDatePicker.getValue();
        if (date == null) {
            Toast.warning(MainApplication.primaryStage, "Pick a date first.");
            return;
        }
        String course = attendanceCourseCombo.getValue();
        if (course == null || course.trim().isEmpty()) {
            Toast.warning(MainApplication.primaryStage, "Select a course first.");
            return;
        }
        Attendance a = new Attendance();
        a.setStudentId(s.getStudentId());
        a.setCourse(course.trim());
        a.setFaculty(s.getFaculty());
        a.setDepartment(s.getDepartment());
        a.setProgram(s.getProgram());
        a.setDate(date);
        a.setStatus(status);
        a.setTimeIn(LocalTime.now());
        a.setMethod("MANUAL");
        a.setLocation(LocationService.currentLocation());
        try {
            new AttendanceDAO().markSingle(a);
            Toast.success(MainApplication.primaryStage,
                    s.getFullName() + " marked " + status + " for " + date);
            refreshAttendanceStatus();
        } catch (SQLException e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Could not mark attendance: " + e.getMessage());
        }
    }

    private void loadAll() {
        try {
            items.setAll(new StudentDAO().findAll());
        } catch (SQLException e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Failed to load students: " + e.getMessage());
        }
        updateStatus();
    }

    private void updateStatus() {
        statusLabel.setText(items.size() + " student" + (items.size() == 1 ? "" : "s"));
    }

    @FXML
    private void onSearch() {
        try {
            items.setAll(new StudentDAO().search(searchField.getText()));
        } catch (SQLException e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Search failed: " + e.getMessage());
        }
        updateStatus();
    }

    @FXML
    private void onShowAll() {
        searchField.clear();
        loadAll();
    }

    @FXML
    private void onAdd() {
        showDialog(null).ifPresent(s -> {
            try {
                if (new StudentDAO().insert(s)) {
                    Toast.success(MainApplication.primaryStage, "Student added: " + s.getFullName());
                    loadAll();
                } else {
                    Toast.warning(MainApplication.primaryStage, "Student ID already exists: " + s.getStudentId());
                }
            } catch (SQLException e) {
                e.printStackTrace();
                Toast.error(MainApplication.primaryStage, "Could not add student: " + e.getMessage());
            }
        });
    }

    @FXML
    private void onEdit() {
        Student selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Toast.warning(MainApplication.primaryStage, "Select a student to edit first.");
            return;
        }
        showDialog(selected).ifPresent(s -> {
            try {
                new StudentDAO().update(s);
                Toast.success(MainApplication.primaryStage, "Student updated: " + s.getFullName());
                loadAll();
            } catch (SQLException e) {
                e.printStackTrace();
                Toast.error(MainApplication.primaryStage, "Could not update student: " + e.getMessage());
            }
        });
    }

    @FXML
    private void onDelete() {
        Student selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Toast.warning(MainApplication.primaryStage, "Select a student to delete first.");
            return;
        }
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.initOwner(MainApplication.primaryStage);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete student " + selected.getFullName() + "?");
        alert.setContentText("This permanently removes the student record and cannot be undone.");
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                new StudentDAO().delete(selected.getId());
                Toast.success(MainApplication.primaryStage, "Student deleted: " + selected.getFullName());
                loadAll();
            } catch (SQLException e) {
                e.printStackTrace();
                Toast.error(MainApplication.primaryStage, "Could not delete student: " + e.getMessage());
            }
        }
    }

    @FXML
    private void onQr() {
        Student selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Toast.warning(MainApplication.primaryStage, "Select a student to generate a QR code.");
            return;
        }
        QRDialog.show(MainApplication.primaryStage, selected);
    }

    private Optional<Student> showDialog(Student existing) {
        try {
            FXMLLoader loader = MainApplication.loader("fxml/student-dialog.fxml");
            DialogPane pane = loader.load();
            StudentDialogController ctrl = loader.getController();
            ctrl.setExisting(existing);

            Dialog<ButtonType> dialog = new Dialog<>();
            dialog.initOwner(MainApplication.primaryStage);
            dialog.setTitle(existing == null ? "Add Student" : "Edit Student");
            dialog.setDialogPane(pane);
            dialog.setResultConverter(bt -> {
                if (bt == ButtonType.OK) {
                    return ctrl.validate() ? bt : null;
                }
                return bt;
            });

            Optional<ButtonType> result = dialog.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                return Optional.of(ctrl.buildStudent());
            }
        } catch (IOException e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Could not open student form.");
        }
        return Optional.empty();
    }
}
