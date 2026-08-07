package com.example.demo1.controller;

import com.example.demo1.MainApplication;
import com.example.demo1.Session;
import com.example.demo1.Settings;
import com.example.demo1.db.DBConnection;
import com.example.demo1.db.UserDAO;
import com.example.demo1.model.User;
import com.example.demo1.util.EmailUtil;
import com.example.demo1.util.FingerprintDialog;
import com.example.demo1.util.NotificationUtil;
import com.example.demo1.util.ReminderService;
import com.example.demo1.util.Toast;
import javafx.fxml.FXML;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import javax.mail.MessagingException;
import java.sql.SQLException;

public class SettingsController {

    @FXML
    private CheckBox darkModeCheck;
    @FXML
    private TextField dbHostField;
    @FXML
    private TextField dbPortField;
    @FXML
    private TextField dbNameField;
    @FXML
    private TextField dbUserField;
    @FXML
    private PasswordField dbPassField;
    @FXML
    private CheckBox dbSslCheck;
    @FXML
    private Label dbStatusLabel;
    @FXML
    private TextField emailHostField;
    @FXML
    private TextField emailPortField;
    @FXML
    private TextField emailUserField;
    @FXML
    private PasswordField emailPassField;
    @FXML
    private TextField emailToField;
    @FXML
    private CheckBox emailTlsCheck;
    @FXML
    private Label emailStatusLabel;
    @FXML
    private CheckBox reminderEnabledCheck;
    @FXML
    private TextField reminderTimeField;
    @FXML
    private CheckBox fingerprintEnabledCheck;
    @FXML
    private TextField fingerprintIdField;
    @FXML
    private Label fingerprintStatusLabel;
    @FXML
    private PasswordField currentPassField;
    @FXML
    private PasswordField newPassField;
    @FXML
    private PasswordField confirmPassField;
    @FXML
    private Label accountStatusLabel;

    @FXML
    public void initialize() {
        Settings s = MainApplication.settings;
        darkModeCheck.setSelected(s.isDarkTheme());
        dbHostField.setText(s.getDbHost());
        dbPortField.setText(s.getDbPort());
        dbNameField.setText(s.getDbName());
        dbUserField.setText(s.getDbUser());
        dbPassField.setText(s.getDbPassword());
        dbSslCheck.setSelected(s.isDbUseSsl());
        emailHostField.setText(s.getEmailHost());
        emailPortField.setText(s.getEmailPort());
        emailUserField.setText(s.getEmailUser());
        emailPassField.setText(s.getEmailPassword());
        emailTlsCheck.setSelected(s.isEmailStartTls());
        reminderEnabledCheck.setSelected(s.isReminderEnabled());
        reminderTimeField.setText(s.getReminderTime());
        refreshFingerprintUi();
    }

    // ----- Appearance -----

    @FXML
    private void onApplyTheme() {
        MainApplication.settings.setDarkTheme(darkModeCheck.isSelected());
        MainApplication.settings.save();
        MainApplication.refreshTheme();
        Toast.success(MainApplication.primaryStage, "Theme updated");
    }

    // ----- Database -----

    @FXML
    private void onTestDb() {
        try {
            DBConnection.testConnection(MainApplication.settings);
            dbStatusLabel.setText("Connection OK to " + MainApplication.settings.getDbHost()
                    + ":" + MainApplication.settings.getDbPort());
            Toast.success(MainApplication.primaryStage, "MySQL connection OK");
        } catch (SQLException e) {
            dbStatusLabel.setText("Connection failed: " + e.getMessage());
            Toast.error(MainApplication.primaryStage, "MySQL connection failed");
        }
    }

    @FXML
    private void onSaveDb() {
        Settings s = MainApplication.settings;
        s.setDbHost(dbHostField.getText().trim());
        s.setDbPort(dbPortField.getText().trim());
        s.setDbName(dbNameField.getText().trim());
        s.setDbUser(dbUserField.getText().trim());
        s.setDbPassword(dbPassField.getText());
        s.setDbUseSsl(dbSslCheck.isSelected());
        try {
            DBConnection.configure(s);
            s.save();
            dbStatusLabel.setText("Connected to " + s.getDbName() + " at " + s.getDbHost() + ":" + s.getDbPort());
            Toast.success(MainApplication.primaryStage, "Database connected");
        } catch (SQLException e) {
            MainApplication.settings = Settings.load();
            Settings saved = MainApplication.settings;
            dbHostField.setText(saved.getDbHost());
            dbPortField.setText(saved.getDbPort());
            dbNameField.setText(saved.getDbName());
            dbUserField.setText(saved.getDbUser());
            dbPassField.setText(saved.getDbPassword());
            dbSslCheck.setSelected(saved.isDbUseSsl());
            dbStatusLabel.setText("Connection failed: " + e.getMessage()
                    + " - previous database settings remain active.");
            Toast.error(MainApplication.primaryStage, "Database connection failed - previous settings kept");
        }
    }

    // ----- Email -----

    @FXML
    private void onSaveEmail() {
        Settings s = MainApplication.settings;
        s.setEmailHost(emailHostField.getText().trim());
        s.setEmailPort(emailPortField.getText().trim());
        s.setEmailUser(emailUserField.getText().trim());
        s.setEmailPassword(emailPassField.getText());
        s.setEmailStartTls(emailTlsCheck.isSelected());
        s.save();
        emailStatusLabel.setText("SMTP settings saved");
        Toast.success(MainApplication.primaryStage, "SMTP settings saved");
    }

    @FXML
    private void onSendTestEmail() {
        Settings s = MainApplication.settings;
        String to = emailToField.getText() == null ? "" : emailToField.getText().trim();
        if (s.getEmailHost().isEmpty() || s.getEmailUser().isEmpty() || to.isEmpty()) {
            Toast.warning(MainApplication.primaryStage, "Fill in SMTP host, username and recipient first.");
            return;
        }
        try {
            EmailUtil.send(s, to, "Test email - Student Attendance System",
                    "If you can read this, email sharing is configured correctly.", null);
            emailStatusLabel.setText("Test email sent to " + to);
            Toast.success(MainApplication.primaryStage, "Test email sent");
        } catch (MessagingException e) {
            emailStatusLabel.setText("Send failed: " + e.getMessage());
            Toast.error(MainApplication.primaryStage, "Test email failed");
        }
    }

    // ----- Reminders -----

    @FXML
    private void onSaveReminder() {
        Settings s = MainApplication.settings;
        s.setReminderEnabled(reminderEnabledCheck.isSelected());
        s.setReminderTime(reminderTimeField.getText().trim());
        s.save();
        restartReminder();
        Toast.success(MainApplication.primaryStage, "Reminder settings saved");
    }

    @FXML
    private void onRemindNow() {
        restartReminder();
        ReminderService.remindNow();
    }

    private void restartReminder() {
        ReminderService.start(MainApplication.settings, () -> NotificationUtil.show(
                MainApplication.primaryStage,
                "Attendance Reminder",
                "It's time to mark today's attendance."));
    }

    // ----- Fingerprint -----

    @FXML
    private void onToggleFingerprint() {
        Settings s = MainApplication.settings;
        s.setFingerprintEnabled(fingerprintEnabledCheck.isSelected());
        s.save();
        refreshFingerprintUi();
        Toast.success(MainApplication.primaryStage,
                fingerprintEnabledCheck.isSelected() ? "Fingerprint login enabled" : "Fingerprint login disabled");
    }

    @FXML
    private void onEnrollFingerprint() {
        FingerprintDialog.showEnroll(MainApplication.primaryStage,
                "Hold to enroll your fingerprint", id -> {
                    Settings s = MainApplication.settings;
                    s.setFingerprintId(id);
                    s.setFingerprintEnabled(true);
                    s.save();
                    refreshFingerprintUi();
                    Toast.success(MainApplication.primaryStage, "Fingerprint enrolled successfully");
                });
    }

    @FXML
    private void onClearFingerprint() {
        Settings s = MainApplication.settings;
        s.setFingerprintId("");
        s.setFingerprintEnabled(false);
        s.save();
        refreshFingerprintUi();
        Toast.warning(MainApplication.primaryStage, "Fingerprint enrollment cleared");
    }

    @FXML
    private void onTestFingerprint() {
        FingerprintDialog.show(MainApplication.primaryStage, "Hold to verify your fingerprint", () ->
                Toast.success(MainApplication.primaryStage, "Fingerprint verified"));
    }

    private void refreshFingerprintUi() {
        Settings s = MainApplication.settings;
        boolean enrolled = s.isFingerprintEnrolled();
        fingerprintIdField.setText(enrolled ? s.getFingerprintId() : "Not enrolled");
        fingerprintIdField.setDisable(true);
        fingerprintEnabledCheck.setSelected(s.isFingerprintEnabled());
        fingerprintEnabledCheck.setDisable(!enrolled);
        fingerprintStatusLabel.setText(enrolled
                ? "Registered: " + s.getFingerprintId()
                : "No fingerprint registered yet - press \"Scan & Enroll Fingerprint\" first.");
    }

    // ----- Account -----

    @FXML
    private void onChangePassword() {
        String current = currentPassField.getText();
        String next = newPassField.getText();
        String confirm = confirmPassField.getText();
        if (Session.currentUser == null) {
            accountStatusLabel.setText("You are not signed in.");
            return;
        }
        if (current == null || current.isEmpty() || next == null || next.isEmpty() || confirm == null || confirm.isEmpty()) {
            accountStatusLabel.setText("Fill in all three fields.");
            return;
        }
        if (!next.equals(confirm)) {
            accountStatusLabel.setText("New password and confirmation do not match.");
            return;
        }
        if (next.length() < 6) {
            accountStatusLabel.setText("New password must be at least 6 characters.");
            return;
        }
        try {
            UserDAO dao = new UserDAO();
            User verified = dao.authenticate(Session.currentUser.getUsername(), current);
            if (verified == null) {
                accountStatusLabel.setText("Current password is incorrect.");
                return;
            }
            if (dao.changePassword(Session.currentUser.getUsername(), next)) {
                currentPassField.clear();
                newPassField.clear();
                confirmPassField.clear();
                accountStatusLabel.setText("Password changed successfully.");
                Toast.success(MainApplication.primaryStage, "Password changed successfully");
            } else {
                accountStatusLabel.setText("Could not change password.");
            }
        } catch (SQLException e) {
            accountStatusLabel.setText("Database error: " + e.getMessage());
        }
    }
}
