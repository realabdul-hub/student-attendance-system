package com.example.demo1.controller;

import com.example.demo1.MainApplication;
import com.example.demo1.db.AttendanceDAO;
import com.example.demo1.db.StudentDAO;
import com.example.demo1.util.Toast;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public class HomeController {

    @FXML
    private Label statStudents;
    @FXML
    private Label statPresent;
    @FXML
    private Label statToday;
    @FXML
    private Label statRate;
    @FXML
    private BarChart<String, Number> courseChart;
    @FXML
    private PieChart todayPie;
    @FXML
    private LineChart<String, Number> trendChart;

    @FXML
    public void initialize() {
        loadStats();
    }

    private void loadStats() {
        try {
            StudentDAO studentDAO = new StudentDAO();
            AttendanceDAO attendanceDAO = new AttendanceDAO();

            int totalStudents = studentDAO.count();
            statStudents.setText(String.valueOf(totalStudents));

            long[] today = attendanceDAO.summary(null, LocalDate.now(), LocalDate.now(), "");
            statToday.setText(String.valueOf(today[0]));
            statPresent.setText(String.valueOf(today[1]));

            long[] overall = attendanceDAO.summary(null, null, null, "");
            int rate = overall[0] == 0 ? 0 : (int) Math.round(overall[1] * 100.0 / overall[0]);
            statRate.setText(rate + "%");

            Map<String, Integer> byCourse = studentDAO.countByCourse();
            XYChart.Series<String, Number> series = new XYChart.Series<>();
            series.setName("Students");
            for (Map.Entry<String, Integer> e : byCourse.entrySet()) {
                series.getData().add(new XYChart.Data<>(String.valueOf(e.getKey()), e.getValue()));
            }
            courseChart.getData().setAll(series);

            PieChart.Data present = new PieChart.Data("Present", today[1]);
            PieChart.Data absent = new PieChart.Data("Absent", today[2]);
            PieChart.Data late = new PieChart.Data("Late", today[3]);
            todayPie.setData(FXCollections.observableArrayList(present, absent, late));

            LocalDate to = LocalDate.now();
            LocalDate from = to.minusDays(13);
            Map<LocalDate, Integer> trend = attendanceDAO.rateOverTime(null, from, to);
            XYChart.Series<String, Number> trendSeries = new XYChart.Series<>();
            trendSeries.setName("Attendance %");
            DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM");
            for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
                Integer pct = trend.get(d);
                trendSeries.getData().add(new XYChart.Data<>(d.format(fmt), pct == null ? 0 : pct));
            }
            trendChart.getData().setAll(trendSeries);
        } catch (SQLException e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Could not load dashboard data: " + e.getMessage());
        }
    }
}
