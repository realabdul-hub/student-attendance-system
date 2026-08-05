package com.example.demo1.util;

import com.example.demo1.AppPaths;
import com.example.demo1.MainApplication;
import com.example.demo1.model.Student;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.io.File;

public final class QRDialog {

    private QRDialog() {
    }

    public static void show(Window owner, Student student) {
        Stage stage = new Stage();
        if (owner != null) {
            stage.initOwner(owner);
            stage.initModality(Modality.APPLICATION_MODAL);
        }
        stage.setTitle("QR Code - " + student.getStudentId());

        Label title = new Label(student.getStudentId() + " - " + student.getFullName());
        title.setStyle("-fx-font-size: 14px; -fx-font-weight: bold;");
        ImageView view = new ImageView();
        view.setFitWidth(240);
        view.setFitHeight(240);
        view.setPreserveRatio(true);
        Button save = new Button("Save PNG");
        save.setDefaultButton(true);
        save.getStyleClass().add("btn-primary");

        VBox box = new VBox(14, title, view, save);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(24));
        Scene scene = new Scene(box, 340, 390);
        MainApplication.applyTheme(scene);
        stage.setScene(scene);

        try {
            view.setImage(ImageUtil.toFxImage(QRUtil.generate(QRUtil.payloadFor(student.getStudentId()), 300)));
        } catch (Exception e) {
            Toast.error(owner, "QR generation failed: " + e.getMessage());
            return;
        }

        save.setOnAction(e -> {
            FileChooser fc = new FileChooser();
            fc.setTitle("Save QR code");
            fc.setInitialDirectory(AppPaths.exportsDir().toFile());
            fc.setInitialFileName(student.getStudentId() + "_qr.png");
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("PNG image", "*.png"));
            File file = fc.showSaveDialog(stage);
            if (file != null) {
                try {
                    QRUtil.savePng(file.toPath(), QRUtil.payloadFor(student.getStudentId()), 300);
                    Toast.success(stage, "QR saved: " + file.getName());
                } catch (Exception ex) {
                    Toast.error(stage, "Save failed: " + ex.getMessage());
                }
            }
        });

        stage.show();
    }
}
