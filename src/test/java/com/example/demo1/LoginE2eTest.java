package com.example.demo1;

import com.example.demo1.db.DBConnection;
import com.example.demo1.db.StudentDAO;
import com.example.demo1.model.Student;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.nio.file.Files;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end UI test: starts the real JavaFX toolkit, loads the login view,
 * signs in as admin and asserts the dashboard + home statistics render with
 * data from a live MySQL database. Uses an isolated database and is skipped
 * when MySQL is unreachable.
 */
@EnabledIf("mysqlAvailable")
class LoginE2eTest {

    private static final String HOST = System.getProperty("test.mysql.host", "localhost");
    private static final String PORT = System.getProperty("test.mysql.port", "3306");
    private static final String USER = System.getProperty("test.mysql.user", "root");
    private static final String PASSWORD = System.getProperty("test.mysql.password", "Ratty@35");
    private static final String DB = System.getProperty("test.mysql.db", "student_attendance_e2e");
    private static Settings e2eSettings;

    static boolean mysqlAvailable() {
        try {
            DriverManager.setLoginTimeout(5);
            try (Connection c = DriverManager.getConnection(
                    "jdbc:mysql://" + HOST + ":" + PORT + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                    USER, PASSWORD)) {
                return c.isValid(2);
            }
        } catch (Exception e) {
            return false;
        }
    }

    @BeforeAll
    static void setUp() throws Exception {
        Settings s = Settings.load(Files.createTempDirectory("e2e").resolve("app.properties"));
        s.setDbHost(HOST);
        s.setDbPort(PORT);
        s.setDbUser(USER);
        s.setDbPassword(PASSWORD);
        s.setDbName(DB);
        DBConnection.configure(s);
        e2eSettings = s;

        Student seeded = new Student();
        seeded.setStudentId("E2E-001");
        seeded.setFullName("E2E User");
        seeded.setCourse("Computer Science");
        if (!new StudentDAO().exists("E2E-001")) {
            new StudentDAO().insert(seeded);
        }

        CountDownLatch latch = new CountDownLatch(1);
        try {
            Platform.startup(latch::countDown);
            assertTrue(latch.await(20, TimeUnit.SECONDS));
        } catch (IllegalStateException alreadyRunning) {
            // toolkit already started by another test class in this JVM
        }
    }

    @AfterAll
    static void tearDown() throws Exception {
        try (Connection c = DriverManager.getConnection(
                "jdbc:mysql://" + HOST + ":" + PORT + "/?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                USER, PASSWORD);
             Statement st = c.createStatement()) {
            st.executeUpdate("DROP DATABASE IF EXISTS `" + DB + "`");
        }
    }

    @Test
    void signInNavigatesToDashboardWithLiveStats() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AssertionError[] failure = new AssertionError[1];
        Platform.runLater(() -> {
            try {
                MainApplication.settings = e2eSettings;
                MainApplication.primaryStage = new Stage();
                Parent login = MainApplication.loadFxml("fxml/login-view.fxml");
                Scene scene = new Scene(login);
                MainApplication.primaryStage.setScene(scene);
                MainApplication.primaryStage.show();

                TextField username = (TextField) scene.lookup("#usernameField");
                PasswordField password = (PasswordField) scene.lookup("#passwordField");
                Button signIn = (Button) scene.lookup("#signInBtn");
                assertNotNull(username);
                assertNotNull(password);
                assertNotNull(signIn);
                username.setText("admin");
                password.setText("admin123");
                signIn.fire();

                Scene after = MainApplication.primaryStage.getScene();
                assertNotNull(after);
                Label pageTitle = (Label) after.lookup("#pageTitle");
                assertNotNull(pageTitle, "dashboard pageTitle not found after login");
                assertEquals("Dashboard", pageTitle.getText());

                Label statStudents = (Label) after.lookup("#statStudents");
                assertNotNull(statStudents, "home stats not rendered");
                assertEquals("1", statStudents.getText(), "home should show the seeded student");

                assertNotNull(Session.currentUser, "session must be established");
                assertEquals("admin", Session.currentUser.getUsername());

                MainApplication.primaryStage.close();
            } catch (Throwable t) {
                failure[0] = t instanceof AssertionError ae ? ae : new AssertionError(t);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(90, TimeUnit.SECONDS), "UI flow timed out");
        if (failure[0] != null) {
            throw failure[0];
        }
    }
}
