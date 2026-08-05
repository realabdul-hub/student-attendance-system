package com.example.demo1;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class MainApplication extends Application {

    public static final String APP_NAME = "Student Attendance System";
    public static final String VERSION = "1.0.0";

    public static Stage primaryStage;
    public static Settings settings;

    @Override
    public void start(Stage stage) {
        primaryStage = stage;
        settings = Settings.load();
        stage.setTitle(APP_NAME);
        stage.setMinWidth(1024);
        stage.setMinHeight(640);
        showSplash();
        stage.show();
    }

    public static void showSplash() {
        switchScene("fxml/splash-view.fxml", APP_NAME);
    }

    public static void showLogin() {
        switchScene("fxml/login-view.fxml", APP_NAME + " - Login");
    }

    public static void showDashboard() {
        switchScene("fxml/dashboard-view.fxml", APP_NAME + " - Dashboard");
    }

    public static Parent loadFxml(String fxml) throws IOException {
        URL url = MainApplication.class.getResource(fxml);
        if (url == null) {
            throw new IOException("FXML resource not found: " + fxml);
        }
        return new FXMLLoader(url).load();
    }

    public static FXMLLoader loader(String fxml) {
        return new FXMLLoader(MainApplication.class.getResource(fxml));
    }

    public static void switchScene(String fxml, String title) {
        try {
            Parent root = loadFxml(fxml);
            Scene scene = new Scene(root);
            applyTheme(scene);
            primaryStage.setScene(scene);
            primaryStage.setTitle(title);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void applyTheme(Scene scene) {
        scene.getStylesheets().clear();
        String appCss = styleUrl("css/app.css");
        if (appCss != null) {
            scene.getStylesheets().add(appCss);
        }
        if (settings != null && settings.isDarkTheme()) {
            String darkCss = styleUrl("css/dark.css");
            if (darkCss != null) {
                scene.getStylesheets().add(darkCss);
            }
        }
    }

    public static String styleUrl(String path) {
        URL url = MainApplication.class.getResource(path);
        return url == null ? null : url.toExternalForm();
    }

    public static void refreshTheme() {
        if (primaryStage != null && primaryStage.getScene() != null) {
            applyTheme(primaryStage.getScene());
        }
    }
}
