package com.example.demo1.controller;

import com.example.demo1.MainApplication;
import com.example.demo1.Session;
import com.example.demo1.util.NotificationUtil;
import com.example.demo1.util.ReminderService;
import com.example.demo1.util.Toast;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class DashboardController {

    @FXML
    private Label pageTitle;
    @FXML
    private Label userLabel;
    @FXML
    private Button themeButton;
    @FXML
    private StackPane contentHost;
    @FXML
    private Button navHome;
    @FXML
    private Button navStudents;
    @FXML
    private Button navAttendance;
    @FXML
    private Button navReports;
    @FXML
    private Button navQr;
    @FXML
    private Button navBackup;
    @FXML
    private Button navUsers;
    @FXML
    private Button navSettings;

    private final List<Button> navButtons = new ArrayList<>();
    private Refreshable currentView;

    @FXML
    public void initialize() {
        navButtons.addAll(List.of(navHome, navStudents, navAttendance, navReports, navQr, navBackup, navUsers, navSettings));
        userLabel.setText(Session.currentUser != null ? "Signed in: " + Session.currentUser.getFullName() : "");
        updateThemeButton();
        loadView("fxml/home-view.fxml", "Dashboard", navHome);

        ReminderService.start(MainApplication.settings, () -> NotificationUtil.show(
                MainApplication.primaryStage,
                "Attendance Reminder",
                "It's time to mark today's attendance."));

        Timeline autoRefresh = new Timeline(new KeyFrame(Duration.seconds(30), e -> refreshCurrent()));
        autoRefresh.setCycleCount(Timeline.INDEFINITE);
        autoRefresh.play();
    }

    private void refreshCurrent() {
        if (currentView != null) {
            try {
                currentView.refresh();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    @FXML
    private void navDashboard() {
        loadView("fxml/home-view.fxml", "Dashboard", navHome);
    }

    @FXML
    private void navStudents() {
        loadView("fxml/students-view.fxml", "Students", navStudents);
    }

    @FXML
    private void navAttendance() {
        loadView("fxml/attendance-view.fxml", "Mark Attendance", navAttendance);
    }

    @FXML
    private void navReports() {
        loadView("fxml/reports-view.fxml", "Attendance Reports", navReports);
    }

    @FXML
    private void navQr() {
        loadView("fxml/qr-view.fxml", "QR Code Center", navQr);
    }

    @FXML
    private void navBackup() {
        loadView("fxml/backup-view.fxml", "Backup & Restore", navBackup);
    }

    @FXML
    private void navUsers() {
        loadView("fxml/users-view.fxml", "Users", navUsers);
    }

    @FXML
    private void navSettings() {
        loadView("fxml/settings-view.fxml", "Settings", navSettings);
    }

    @FXML
    private void onToggleTheme() {
        boolean dark = !MainApplication.settings.isDarkTheme();
        MainApplication.settings.setDarkTheme(dark);
        MainApplication.settings.save();
        MainApplication.refreshTheme();
        updateThemeButton();
        Toast.success(MainApplication.primaryStage, dark ? "Dark mode enabled" : "Light mode enabled");
    }

    @FXML
    private void onLogout() {
        ReminderService.stop();
        Session.currentUser = null;
        MainApplication.showLogin();
    }

    private void updateThemeButton() {
        themeButton.setText(MainApplication.settings.isDarkTheme() ? "Light Mode" : "Dark Mode");
    }

    private void loadView(String fxml, String title, Button selected) {
        try {
            FXMLLoader loader = MainApplication.loader(fxml);
            Parent view = loader.load();
            contentHost.getChildren().setAll(view);
            currentView = loader.getController() instanceof Refreshable r ? r : null;
            pageTitle.setText(title);
            for (Button b : navButtons) {
                b.getStyleClass().remove("selected");
            }
            if (selected != null) {
                selected.getStyleClass().add("selected");
            }
        } catch (IOException e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Failed to load view: " + fxml);
        }
    }
}
