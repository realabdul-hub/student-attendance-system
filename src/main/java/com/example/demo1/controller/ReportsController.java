package com.example.demo1.controller;

import com.example.demo1.AppPaths;
import com.example.demo1.MainApplication;
import com.example.demo1.db.AttendanceDAO;
import com.example.demo1.db.StudentDAO;
import com.example.demo1.model.Attendance;
import com.example.demo1.util.CsvUtil;
import com.example.demo1.util.DateUtil;
import com.example.demo1.util.EmailUtil;
import com.example.demo1.util.ExcelUtil;
import com.example.demo1.util.PDFUtil;
import com.example.demo1.util.Toast;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputDialog;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ReportsController implements Refreshable {

    private static final String[] HEADERS = {
            "Date", "Student ID", "Name", "Course", "Status", "Time In", "Method", "Location"
    };

    @FXML
    private ComboBox<String> facultyCombo;
    @FXML
    private ComboBox<String> departmentCombo;
    @FXML
    private ComboBox<String> programCombo;
    @FXML
    private ComboBox<String> courseCombo;
    @FXML
    private DatePicker fromPicker;
    @FXML
    private DatePicker toPicker;
    @FXML
    private TextField searchField;
    @FXML
    private TableView<Attendance> table;
    @FXML
    private TableColumn<Attendance, String> colDate;
    @FXML
    private TableColumn<Attendance, String> colStudentId;
    @FXML
    private TableColumn<Attendance, String> colName;
    @FXML
    private TableColumn<Attendance, String> colCourse;
    @FXML
    private TableColumn<Attendance, String> colStatus;
    @FXML
    private TableColumn<Attendance, String> colTime;
    @FXML
    private TableColumn<Attendance, String> colMethod;
    @FXML
    private TableColumn<Attendance, String> colLocation;
    @FXML
    private Label statTotal;
    @FXML
    private Label statPresent;
    @FXML
    private Label statAbsent;
    @FXML
    private Label statRate;
    @FXML
    private PieChart pieChart;
    @FXML
    private BarChart<String, Number> courseChart;

    private final ObservableList<Attendance> items = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        colDate.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(DateUtil.format(d.getValue().getDate())));
        colStudentId.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getStudentId()));
        colName.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getStudentName()));
        colCourse.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getCourse()));
        colStatus.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getStatus()));
        colTime.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(
                d.getValue().getTimeIn() == null ? "" : d.getValue().getTimeIn().toString()));
        colMethod.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getMethod()));
        colLocation.setCellValueFactory(d -> new ReadOnlyObjectWrapper<>(d.getValue().getLocation()));
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText("");
                    setStyle("");
                    return;
                }
                setText(item);
                String color = switch (item) {
                    case "PRESENT" -> "#16a34a";
                    case "ABSENT" -> "#dc2626";
                    default -> "#d97706";
                };
                setStyle("-fx-text-fill: " + color + "; -fx-font-weight: bold;");
            }
        });
        table.setItems(items);
        try {
            StudentDAO dao = new StudentDAO();
            facultyCombo.getItems().setAll(dao.distinctFaculties());
            departmentCombo.getItems().setAll(dao.distinctDepartments());
            programCombo.getItems().setAll(dao.distinctPrograms());
            courseCombo.getItems().setAll(dao.distinctCourses());
        } catch (SQLException e) {
            e.printStackTrace();
        }
        loadReport(false);
    }

    @Override
    public void refresh() {
        loadReport(true);
    }

    @FXML
    private void onGenerate() {
        loadReport(false);
    }

    @FXML
    private void onReset() {
        facultyCombo.setValue(null);
        departmentCombo.setValue(null);
        programCombo.setValue(null);
        courseCombo.setValue(null);
        fromPicker.setValue(null);
        toPicker.setValue(null);
        searchField.clear();
        loadReport(false);
    }

    private void loadReport(boolean quiet) {
        try {
            AttendanceDAO dao = new AttendanceDAO();
            String faculty = facultyCombo.getValue();
            String department = departmentCombo.getValue();
            String program = programCombo.getValue();
            String course = courseCombo.getValue();
            LocalDate from = fromPicker.getValue();
            LocalDate to = toPicker.getValue();
            String search = searchField.getText();

            List<Attendance> list = dao.findByFilters(faculty, department, program, course, from, to, search);
            items.setAll(list);

            long[] s = dao.summary(faculty, department, program, course, from, to, search);
            statTotal.setText(String.valueOf(s[0]));
            statPresent.setText(String.valueOf(s[1]));
            statAbsent.setText(String.valueOf(s[2]));
            long rate = s[0] == 0 ? 0 : Math.round(s[1] * 100.0 / s[0]);
            statRate.setText(rate + "%");

            pieChart.setData(FXCollections.observableArrayList(
                    new PieChart.Data("Present", s[1]),
                    new PieChart.Data("Absent", s[2]),
                    new PieChart.Data("Late", s[3])));

            Map<String, Integer> byCourse = dao.presentByCourse(from, to);
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Attendance %");
            for (Map.Entry<String, Integer> e : byCourse.entrySet()) {
                series.getData().add(new XYChart.Data<>(e.getKey(), e.getValue()));
            }
            courseChart.getData().setAll(series);
        } catch (SQLException e) {
            e.printStackTrace();
            if (!quiet) {
                Toast.error(MainApplication.primaryStage, "Could not load report: " + e.getMessage());
            }
        }
    }

    @FXML
    private void onPdf() {
        File file = saveDialog("Attendance_Report", "PDF files (*.pdf)", "*.pdf");
        if (file == null) {
            return;
        }
        try {
            PDFUtil.generateReport(file, "Attendance Report" + reportSuffix(), HEADERS, toRows());
            Toast.success(MainApplication.primaryStage, "PDF exported: " + file.getName());
            openInExplorer(file);
        } catch (IOException e) {
            Toast.error(MainApplication.primaryStage, "PDF export failed: " + e.getMessage());
        }
    }

    @FXML
    private void onExcel() {
        File file = saveDialog("Attendance_Report", "Excel files (*.xlsx)", "*.xlsx");
        if (file == null) {
            return;
        }
        try {
            ExcelUtil.writeXlsx(file, "Attendance", HEADERS, toRows());
            Toast.success(MainApplication.primaryStage, "Excel exported: " + file.getName());
            openInExplorer(file);
        } catch (IOException e) {
            Toast.error(MainApplication.primaryStage, "Excel export failed: " + e.getMessage());
        }
    }

    @FXML
    private void onCsv() {
        File file = saveDialog("Attendance_Report", "CSV files (*.csv)", "*.csv");
        if (file == null) {
            return;
        }
        try {
            CsvUtil.writeCsv(file, HEADERS, toRows());
            Toast.success(MainApplication.primaryStage, "CSV exported: " + file.getName());
            openInExplorer(file);
        } catch (IOException e) {
            Toast.error(MainApplication.primaryStage, "CSV export failed: " + e.getMessage());
        }
    }

    @FXML
    private void onEmail() {
        if (MainApplication.settings.getEmailHost().isEmpty()) {
            Toast.warning(MainApplication.primaryStage, "Configure SMTP in Settings before sending email.");
            return;
        }
        TextInputDialog input = new TextInputDialog();
        input.initOwner(MainApplication.primaryStage);
        input.setTitle("Email Report");
        input.setHeaderText("Send the current report as a PDF attachment");
        input.setContentText("Recipient email:");
        Optional<String> result = input.showAndWait();
        result.ifPresent(to -> {
            if (to == null || to.trim().isEmpty()) {
                Toast.warning(MainApplication.primaryStage, "No recipient entered.");
                return;
            }
            try {
                File tmp = File.createTempFile("attendance_report", ".pdf", AppPaths.exportsDir().toFile());
                PDFUtil.generateReport(tmp, "Attendance Report" + reportSuffix(), HEADERS, toRows());
                EmailUtil.send(MainApplication.settings, to.trim(),
                        "Attendance Report" + reportSuffix(),
                        "Please find the attendance report attached.\n\n- Student Attendance System",
                        tmp);
                Toast.success(MainApplication.primaryStage, "Email sent to " + to.trim());
            } catch (Exception e) {
                Toast.error(MainApplication.primaryStage, "Email failed: " + e.getMessage());
            }
        });
    }

    private String reportSuffix() {
        String course = courseCombo.getValue();
        return course == null || course.isEmpty() ? " - All Courses" : " - " + course;
    }

    private List<String[]> toRows() {
        List<String[]> rows = new ArrayList<>();
        for (Attendance a : items) {
            rows.add(new String[]{
                    DateUtil.format(a.getDate()),
                    nvl(a.getStudentId()),
                    nvl(a.getStudentName()),
                    nvl(a.getCourse()),
                    nvl(a.getStatus()),
                    a.getTimeIn() == null ? "" : a.getTimeIn().toString(),
                    nvl(a.getMethod()),
                    nvl(a.getLocation())
            });
        }
        return rows;
    }

    private File saveDialog(String initialName, String desc, String ext) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Export report");
        fc.setInitialDirectory(AppPaths.exportsDir().toFile());
        fc.setInitialFileName(initialName + "_" + LocalDate.now() + ext.substring(1));
        fc.getExtensionFilters().add(new FileChooser.ExtensionFilter(desc, ext));
        return fc.showSaveDialog(MainApplication.primaryStage);
    }

    private void openInExplorer(File file) {
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(file);
            }
        } catch (Exception ignored) {
            // silent - opening the file is a nicety only
        }
    }

    private static String nvl(String s) {
        return s == null ? "" : s;
    }
}
