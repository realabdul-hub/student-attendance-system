package com.example.demo1.util;

import javafx.animation.FadeTransition;
import javafx.animation.PauseTransition;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.stage.Window;
import javafx.util.Duration;

public final class Toast {

    public enum Type { SUCCESS, ERROR, INFO, WARNING }

    private Toast() {
    }

    public static void show(Window owner, String message) {
        show(owner, message, Type.INFO);
    }

    public static void success(Window owner, String message) {
        show(owner, message, Type.SUCCESS);
    }

    public static void error(Window owner, String message) {
        show(owner, message, Type.ERROR);
    }

    public static void warning(Window owner, String message) {
        show(owner, message, Type.WARNING);
    }

    public static void info(Window owner, String message) {
        show(owner, message, Type.INFO);
    }

    public static void show(Window owner, String message, Type type) {
        if (owner == null || owner.getScene() == null || !(owner.getScene().getRoot() instanceof Pane)) {
            return;
        }
        Pane root = (Pane) owner.getScene().getRoot();

        Label label = new Label(message);
        label.getStyleClass().add("toast");
        switch (type) {
            case SUCCESS -> label.getStyleClass().add("toast-success");
            case ERROR -> label.getStyleClass().add("toast-error");
            case WARNING -> label.getStyleClass().add("toast-warning");
            default -> label.getStyleClass().add("toast-info");
        }
        label.setWrapText(true);
        label.setMaxWidth(620);

        StackPane holder = new StackPane(label);
        holder.setAlignment(Pos.BOTTOM_CENTER);
        holder.setMouseTransparent(true);
        holder.setPickOnBounds(false);
        holder.setTranslateY(-18);
        root.getChildren().add(holder);

        holder.setOpacity(0);
        FadeTransition fadeIn = new FadeTransition(Duration.millis(250), holder);
        fadeIn.setToValue(1);
        fadeIn.setOnFinished(e -> {
            PauseTransition pause = new PauseTransition(Duration.millis(2400));
            pause.setOnFinished(e2 -> {
                FadeTransition fadeOut = new FadeTransition(Duration.millis(400), holder);
                fadeOut.setToValue(0);
                fadeOut.setOnFinished(e3 -> root.getChildren().remove(holder));
                fadeOut.play();
            });
            pause.play();
        });
        fadeIn.play();
    }
}
