package com.example.demo1.util;

import com.example.demo1.MainApplication;
import com.example.demo1.Settings;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import java.util.function.Consumer;

/**
 * Interactive fingerprint scanner. The admin presses and HOLDS the scanner button to simulate keeping
 * a finger on the reader; the scan only completes after the print has been read long enough, and
 * releasing too early fails the scan.
 */
public final class FingerprintDialog {

    private static final long REQUIRED_HOLD_MILLIS = 2400;

    private FingerprintDialog() {
    }

    /** Verification: runs {@code onSuccess} only if the scanned print matches the enrolled one.
     * If no fingerprint is enrolled yet, shows a hint instead of scanning. */
    public static void show(Window owner, String prompt, Runnable onSuccess) {
        String enrolled = enrolledId();
        if (enrolled.isEmpty()) {
            notEnrolledAlert(owner);
            return;
        }
        runScan(owner, prompt, enrolled, ok -> {
            if (ok) {
                onSuccess.run();
            }
        });
    }

    /** Enrollment: passes the captured print id to {@code onEnrolled} after a successful scan. */
    public static void showEnroll(Window owner, String prompt, Consumer<String> onEnrolled) {
        runScan(owner, prompt, null, ok -> {
            if (ok) {
                onEnrolled.accept(FingerprintService.currentScanId());
            }
        });
    }

    private static String enrolledId() {
        Settings s = MainApplication.settings;
        return s.getFingerprintId() == null ? "" : s.getFingerprintId().trim();
    }

    private static void notEnrolledAlert(Window owner) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.setTitle("Fingerprint not enrolled");
        alert.setHeaderText("No fingerprint is enrolled yet");
        alert.setContentText("Enroll one first: open Settings -> Fingerprint and press \"Scan & Enroll Fingerprint\".");
        alert.showAndWait();
    }

    private static void runScan(Window owner, String prompt, String expectedId, Consumer<Boolean> onResult) {
        Stage stage = new Stage();
        if (owner != null) {
            stage.initOwner(owner);
            stage.initModality(Modality.APPLICATION_MODAL);
        }
        stage.setTitle("Fingerprint Scanner");

        Canvas pad = new Canvas(150, 150);
        drawPad(pad.getGraphicsContext2D(), -1, false);

        Label status = new Label(prompt);
        status.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        Label hint = new Label("Press and HOLD the button to place your finger on the scanner.\n"
                + "Release too early and the scan fails.  ESC to cancel.");
        hint.setStyle("-fx-text-fill: #94a3b8; -fx-font-size: 11px;");
        hint.setWrapText(true);
        hint.setAlignment(Pos.CENTER);

        Button hold = new Button("Hold finger here to scan");
        hold.getStyleClass().add("btn-primary");
        hold.setStyle("-fx-font-size: 14px;");

        VBox box = new VBox(16, pad, status, hint, hold);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new javafx.geometry.Insets(24));
        Scene scene = new Scene(box, 380, 360);
        MainApplication.applyTheme(scene);
        stage.setScene(scene);

        Timeline[] scanLineTimer = {null};
        boolean[] completed = {false};

        Timeline scanTimeline = new Timeline(
                new KeyFrame(Duration.millis(700), e -> status.setText("Reading fingerprint...")),
                new KeyFrame(Duration.millis(1400), e -> status.setText("Analyzing print...")),
                new KeyFrame(Duration.millis(2000), e -> status.setText("Verifying...")),
                new KeyFrame(Duration.millis(REQUIRED_HOLD_MILLIS), e -> {
                    completed[0] = true;
                    stopScanLine(scanLineTimer);
                    if (expectedId == null
                            || FingerprintService.verify(expectedId, FingerprintService.currentScanId())) {
                        status.setText("Fingerprint verified.");
                        stage.close();
                        onResult.accept(true);
                    } else {
                        status.setText("Fingerprint not recognized. Try again.");
                        drawPad(pad.getGraphicsContext2D(), -1, false);
                        hold.setText("Try again - hold finger here");
                    }
                })
        );
        scanTimeline.setCycleCount(1);

        hold.setOnMousePressed(e -> {
            completed[0] = false;
            hold.setText("Scanning - keep holding...");
            status.setText("Place your finger...");
            drawPad(pad.getGraphicsContext2D(), 0, true);
            scanTimeline.stop();
            scanTimeline.playFromStart();
            startScanLine(pad, scanLineTimer);
        });

        hold.setOnMouseReleased(e -> {
            if (completed[0] || scanTimeline.getStatus() != Timeline.Status.RUNNING) {
                return;
            }
            scanTimeline.stop();
            stopScanLine(scanLineTimer);
            status.setText("Finger lifted too early - hold until the scan finishes.");
            drawPad(pad.getGraphicsContext2D(), -1, false);
            hold.setText("Try again - hold finger here");
        });

        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ESCAPE) {
                stage.close();
            }
        });

        stage.setOnCloseRequest(e -> {
            scanTimeline.stop();
            stopScanLine(scanLineTimer);
        });

        stage.show();
    }

    private static void startScanLine(Canvas pad, Timeline[] holder) {
        Timeline t = new Timeline(new KeyFrame(Duration.millis(25), e -> {
            double phase = (System.nanoTime() % 1500_000_000L) / 1500_000_000.0;
            drawPad(pad.getGraphicsContext2D(), phase, true);
        }));
        t.setCycleCount(Timeline.INDEFINITE);
        holder[0] = t;
        t.play();
    }

    private static void stopScanLine(Timeline[] holder) {
        if (holder[0] != null) {
            holder[0].stop();
            holder[0] = null;
        }
    }

    private static void drawPad(GraphicsContext g, double scanY, boolean scanning) {
        double w = 150, h = 150;
        g.clearRect(0, 0, w, h);
        g.setFill(Color.rgb(30, 41, 59));
        g.fillRoundRect(2, 2, w - 4, h - 4, 18, 18);
        g.setStroke(scanning ? Color.rgb(22, 163, 74) : Color.rgb(148, 163, 184));
        g.setLineWidth(1.5);
        double cx = w / 2, cy = h / 2 + 6;
        for (int i = 0; i < 6; i++) {
            double rx = 14 + i * 9, ry = 9 + i * 6;
            g.strokeArc(cx - rx, cy - ry, rx * 2, ry * 2, 30, 290, ArcType.OPEN);
        }
        g.strokeLine(cx - 14, cy + 34, cx + 14, cy + 34);
        if (scanY >= 0) {
            double y = 6 + scanY * (h - 12);
            if (scanning) {
                g.setFill(Color.rgb(22, 163, 74, 0.15));
                g.fillRoundRect(4, 6, w - 8, y - 6, 18, 18);
            }
            g.setStroke(Color.rgb(22, 163, 74, 0.9));
            g.setLineWidth(2);
            g.strokeLine(4, y, w - 4, y);
        }
    }
}
