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
import javafx.scene.control.Tooltip;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

public class HomeController implements Refreshable {

    @FXML
    private Label statStudents;
    @FXML
    private Label statPresent;
    @FXML
    private Label statToday;
    @FXML
    private Label statRate;
    @FXML
    private Label lastUpdatedLabel;
    @FXML
    private BarChart<String, Number> courseChart;
    @FXML
    private PieChart todayPie;
    @FXML
    private LineChart<String, Number> trendChart;

    @FXML
    public void initialize() {
        loadStats(false);
    }

    @Override
    public void refresh() {
        loadStats(true);
    }

    @FXML
    private void onRefresh() {
        loadStats(false);
        Toast.success(MainApplication.primaryStage, "Dashboard refreshed");
    }

    private void loadStats(boolean quiet) {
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
            attachTooltips(series, " students");

            PieChart.Data present = new PieChart.Data("Present", today[1]);
            PieChart.Data absent = new PieChart.Data("Absent", today[2]);
            PieChart.Data late = new PieChart.Data("Late", today[3]);
            todayPie.setData(FXCollections.observableArrayList(present, absent, late));
            attachTooltips(todayPie);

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
            attachTooltips(trendSeries, "%");

            lastUpdatedLabel.setText("Updated " + LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")));
        } catch (SQLException e) {
            e.printStackTrace();
            if (!quiet) {
                Toast.error(MainApplication.primaryStage, "Could not load dashboard data: " + e.getMessage());
            }
        }
    }

    private static void attachTooltips(XYChart.Series<String, Number> series, String unit) {
        for (XYChart.Data<String, Number> d : series.getData()) {
            d.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    Tooltip.install(node, new Tooltip(d.getXValue() + ": " + d.getYValue() + unit));
                }
            });
        }
    }

    private static void attachTooltips(PieChart pie) {
        for (PieChart.Data d : pie.getData()) {
            d.nodeProperty().addListener((obs, oldNode, node) -> {
                if (node != null) {
                    Tooltip.install(node, new Tooltip(d.getName() + ": " + (int) d.getPieValue()));
                }
            });
        }
    }
}
