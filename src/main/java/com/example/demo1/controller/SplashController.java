package com.example.demo1.controller;

import com.example.demo1.MainApplication;
import com.example.demo1.db.DBConnection;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.util.Duration;

public class SplashController {

    @FXML
    private Label statusLabel;

    @FXML
    public void initialize() {
        Thread dbThread = new Thread(() -> {
            try {
                DBConnection.configure(MainApplication.settings);
                Platform.runLater(() -> statusLabel.setText("MySQL connected - database ready"));
            } catch (Exception e) {
                Platform.runLater(() -> statusLabel.setText("MySQL not reachable - configure it in Settings"));
            }
        }, "splash-db");
        dbThread.setDaemon(true);
        dbThread.start();

        Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(2.6), e -> MainApplication.showLogin()));
        timeline.setCycleCount(1);
        timeline.play();
    }
}
