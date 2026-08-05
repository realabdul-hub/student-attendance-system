package com.example.demo1.util;

import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.ParallelTransition;
import javafx.animation.PauseTransition;
import javafx.animation.TranslateTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;
import javafx.util.Duration;

public final class NotificationUtil {

    private NotificationUtil() {
    }

    public static void show(Window owner, String title, String body) {
        if (owner == null || owner.getScene() == null || !(owner.getScene().getRoot() instanceof Pane)) {
            return;
        }
        Pane root = (Pane) owner.getScene().getRoot();

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("notification-title");
        Label bodyLabel = new Label(body);
        bodyLabel.getStyleClass().add("notification-body");
        bodyLabel.setWrapText(true);
        bodyLabel.setMaxWidth(300);

        VBox box = new VBox(4, titleLabel, bodyLabel);
        box.getStyleClass().add("notification");
        box.setMaxWidth(320);
        box.setAlignment(Pos.TOP_LEFT);

        StackPane holder = new StackPane(box);
        holder.setAlignment(Pos.TOP_RIGHT);
        holder.setMouseTransparent(true);
        holder.setPickOnBounds(false);
        StackPane.setAlignment(box, Pos.TOP_RIGHT);
        holder.setTranslateX(-16);
        holder.setTranslateY(-90);
        holder.setOpacity(0);
        root.getChildren().add(holder);

        TranslateTransition slide = new TranslateTransition(Duration.millis(450), holder);
        slide.setToY(16);
        slide.setInterpolator(Interpolator.EASE_OUT);
        FadeTransition fadeIn = new FadeTransition(Duration.millis(450), holder);
        fadeIn.setToValue(1);

        ParallelTransition enter = new ParallelTransition(slide, fadeIn);
        enter.setOnFinished(e -> {
            PauseTransition pause = new PauseTransition(Duration.millis(5000));
            pause.setOnFinished(e2 -> {
                FadeTransition fadeOut = new FadeTransition(Duration.millis(450), holder);
                fadeOut.setToValue(0);
                fadeOut.setOnFinished(e3 -> root.getChildren().remove(holder));
                fadeOut.play();
            });
            pause.play();
        });
        enter.play();
    }
}
