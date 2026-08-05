package com.example.demo1.util;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;
import com.example.demo1.MainApplication;

public final class FingerprintDialog {

    private FingerprintDialog() {
    }

    /** Shows the simulated fingerprint scanner and runs {@code onSuccess} after a fake scan completes. */
    public static void show(Window owner, String prompt, Runnable onSuccess) {
        Stage stage = new Stage();
        if (owner != null) {
            stage.initOwner(owner);
            stage.initModality(Modality.APPLICATION_MODAL);
        }
        stage.setTitle("Fingerprint Authentication");

        ProgressIndicator indicator = new ProgressIndicator();
        indicator.setPrefSize(64, 64);
        Label status = new Label(prompt);
        status.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        Label hint = new Label("Simulated scanner \u2014 demo build. Press ESC to cancel.");
        hint.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");

        VBox box = new VBox(16, indicator, status, hint);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(30));
        Scene scene = new Scene(box, 360, 240);
        MainApplication.applyTheme(scene);
        stage.setScene(scene);
        stage.show();

        Timeline timeline = new Timeline(
                new KeyFrame(Duration.millis(700), e -> status.setText("Reading fingerprint...")),
                new KeyFrame(Duration.millis(1500), e -> status.setText("Verifying...")),
                new KeyFrame(Duration.millis(2100), e -> {
                    stage.close();
                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                })
        );
        timeline.setCycleCount(1);
        timeline.play();

        stage.setOnCloseRequest(e -> timeline.stop());
    }
}
