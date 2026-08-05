package com.example.demo1.controller;

import com.example.demo1.MainApplication;
import com.example.demo1.Session;
import com.example.demo1.db.DBConnection;
import com.example.demo1.db.UserDAO;
import com.example.demo1.model.User;
import com.example.demo1.util.FingerprintDialog;
import com.example.demo1.util.Toast;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.sql.SQLException;

public class LoginController {

    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label statusLabel;
    @FXML
    private Label dbStatusLabel;

    @FXML
    public void initialize() {
        dbStatusLabel.setText("MySQL: " + (DBConnection.isConfigured() ? "connected" : "not connected"));
    }

    @FXML
    private void onLogin() {
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        String password = passwordField.getText() == null ? "" : passwordField.getText();
        if (username.isEmpty() || password.isEmpty()) {
            showStatus("Username and password are required.");
            return;
        }
        try {
            if (!DBConnection.isConfigured()) {
                DBConnection.configure(MainApplication.settings);
            }
            User user = new UserDAO().authenticate(username, password);
            if (user == null) {
                showStatus("Invalid username or password.");
                return;
            }
            Session.currentUser = user;
            MainApplication.showDashboard();
        } catch (SQLException e) {
            showStatus("Database error: " + e.getMessage());
        }
    }

    @FXML
    private void onFingerprint() {
        if (!MainApplication.settings.isFingerprintEnabled()) {
            showStatus("Fingerprint login is disabled in Settings.");
            return;
        }
        FingerprintDialog.show(MainApplication.primaryStage, "Place your finger to sign in",
                () -> loginAs("admin"));
    }

    @FXML
    private void onDbStatus() {
        try {
            DBConnection.testConnection(MainApplication.settings);
            Toast.success(MainApplication.primaryStage,
                    "MySQL connection OK (" + MainApplication.settings.getDbHost() + ":"
                            + MainApplication.settings.getDbPort() + ")");
            dbStatusLabel.setText("MySQL: connected");
        } catch (SQLException e) {
            Toast.error(MainApplication.primaryStage, "Connection failed: " + e.getMessage());
            dbStatusLabel.setText("MySQL: connection failed");
        }
    }

    private void loginAs(String username) {
        try {
            if (!DBConnection.isConfigured()) {
                DBConnection.configure(MainApplication.settings);
            }
            User user = new UserDAO().findByUsername(username);
            if (user == null) {
                showStatus("No matching account found for fingerprint login.");
                return;
            }
            Session.currentUser = user;
            MainApplication.showDashboard();
        } catch (SQLException e) {
            showStatus("Database error: " + e.getMessage());
        }
    }

    private void showStatus(String message) {
        statusLabel.setText(message);
        statusLabel.setVisible(true);
    }
}
