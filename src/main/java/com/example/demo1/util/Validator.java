package com.example.demo1.util;

import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.TextField;
import javafx.scene.control.Tooltip;

public final class Validator {

    private static final String EMAIL = "^[\\w.%+-]+@[\\w.-]+\\.[A-Za-z]{2,}$";
    private static final String PHONE = "^[0-9+][0-9 ()-]{6,19}$";
    private static final String DIGITS = "^[0-9]{1,}$";

    private Validator() {
    }

    public static boolean required(TextField field, String message) {
        if (field.getText() == null || field.getText().trim().isEmpty()) {
            markInvalid(field, message);
            return false;
        }
        clear(field);
        return true;
    }

    public static boolean matches(TextField field, String regex, String message) {
        if (field.getText() == null || !field.getText().trim().matches(regex)) {
            markInvalid(field, message);
            return false;
        }
        clear(field);
        return true;
    }

    public static boolean email(TextField field) {
        return matches(field, EMAIL, "Enter a valid email address");
    }

    public static boolean phone(TextField field) {
        return matches(field, PHONE, "Enter a valid phone number");
    }

    public static boolean numeric(TextField field) {
        return matches(field, DIGITS, "Enter digits only");
    }

    public static boolean maxLength(TextField field, int max, String message) {
        if (field.getText() != null && field.getText().length() > max) {
            markInvalid(field, message);
            return false;
        }
        clear(field);
        return true;
    }

    public static boolean dateSelected(DatePicker picker, String message) {
        if (picker.getValue() == null) {
            markInvalid(picker, message);
            return false;
        }
        clear(picker);
        return true;
    }

    private static void markInvalid(Control control, String message) {
        control.getStyleClass().remove("field-invalid");
        control.getStyleClass().add("field-invalid");
        Tooltip tooltip = new Tooltip(message);
        tooltip.getStyleClass().add("tooltip-invalid");
        control.setTooltip(tooltip);
    }

    private static void clear(Control control) {
        control.getStyleClass().remove("field-invalid");
        control.setTooltip(null);
    }
}
