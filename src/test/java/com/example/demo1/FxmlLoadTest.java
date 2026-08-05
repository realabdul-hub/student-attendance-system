package com.example.demo1;

import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Smoke test: initializes the JavaFX toolkit and loads every FXML view
 * so controller wiring and view markup are validated without a running MySQL.
 */
class FxmlLoadTest {

    private static final String[] VIEWS = {
            "fxml/login-view.fxml",
            "fxml/dashboard-view.fxml",
            "fxml/home-view.fxml",
            "fxml/students-view.fxml",
            "fxml/student-dialog.fxml",
            "fxml/attendance-view.fxml",
            "fxml/reports-view.fxml",
            "fxml/qr-view.fxml",
            "fxml/backup-view.fxml",
            "fxml/settings-view.fxml",
            "fxml/users-view.fxml"
    };

    @BeforeAll
    static void initFx() throws Exception {
        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
            assertTrue(latch.await(20, TimeUnit.SECONDS));
        } catch (IllegalStateException alreadyRunning) {
            // toolkit already started by another test class in this JVM
        }
        MainApplication.settings = Settings.load();
        CountDownLatch stageLatch = new CountDownLatch(1);
        Platform.runLater(() -> {
            MainApplication.primaryStage = new Stage();
            stageLatch.countDown();
        });
        assertTrue(stageLatch.await(5, TimeUnit.SECONDS));
    }

    @Test
    void allViewsLoadWithoutError() throws Exception {
        List<String> failures = new ArrayList<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            for (String view : VIEWS) {
                try {
                    Parent root = MainApplication.loadFxml(view);
                    assertNotNull(root, "view returned null root: " + view);
                } catch (Exception e) {
                    failures.add(view + " -> " + e);
                }
            }
            done.countDown();
        });
        assertTrue(done.await(90, TimeUnit.SECONDS), "FXML loading timed out");
        assertTrue(failures.isEmpty(), "FXML load failures: " + failures);
    }
}
