package com.example.demo1.controller;

import com.example.demo1.MainApplication;
import com.example.demo1.Session;
import com.example.demo1.db.UserDAO;
import com.example.demo1.model.User;
import com.example.demo1.util.Toast;
import com.example.demo1.util.Validator;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

public class UsersController {

    private static final DateTimeFormatter CREATED = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    @FXML
    private TableView<User> table;
    @FXML
    private TableColumn<User, String> colUsername;
    @FXML
    private TableColumn<User, String> colName;
    @FXML
    private TableColumn<User, String> colRole;
    @FXML
    private TableColumn<User, String> colCreated;
    @FXML
    private Label statusLabel;

    private final ObservableList<User> items = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        colUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        colName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colCreated.setCellValueFactory(new PropertyValueFactory<>("createdAt"));
        colRole.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String role, boolean empty) {
                super.updateItem(role, empty);
                if (empty || role == null) {
                    setGraphic(null);
                    setText(null);
                    return;
                }
                Label pill = new Label(role);
                pill.getStyleClass().add("role-pill");
                pill.getStyleClass().add("ADMIN".equals(role) ? "role-admin" : "role-teacher");
                setGraphic(pill);
                setText(null);
            }
        });
        colCreated.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);
                setText(empty ? null : value);
            }
        });
        colCreated.setCellValueFactory(cell -> {
            LocalDateTime created = cell.getValue().getCreatedAt();
            return new javafx.beans.property.ReadOnlyStringWrapper(created == null ? "" : CREATED.format(created));
        });
        table.setItems(items);
        loadAll();
    }

    private void loadAll() {
        try {
            items.setAll(new UserDAO().findAll());
        } catch (SQLException e) {
            e.printStackTrace();
            Toast.error(MainApplication.primaryStage, "Failed to load users: " + e.getMessage());
        }
        updateStatus();
    }

    private void updateStatus() {
        statusLabel.setText(items.size() + " user" + (items.size() == 1 ? "" : "s"));
    }

    @FXML
    private void onAdd() {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(MainApplication.primaryStage);
        dialog.setTitle("Add User");
        dialog.setHeaderText("Create a login account for a team member.");

        TextField username = new TextField();
        username.setPromptText("e.g. jane");
        TextField fullName = new TextField();
        fullName.setPromptText("e.g. Jane Mwangi");
        PasswordField password = new PasswordField();
        password.setPromptText("Min. 6 characters");
        ComboBox<String> role = new ComboBox<>(FXCollections.observableArrayList("ADMIN", "TEACHER"));
        role.setValue("TEACHER");

        GridPane grid = dialogGrid(
                row("Username", username),
                row("Full Name", fullName),
                row("Password", password),
                row("Role", role));
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK) {
                boolean ok = Validator.required(username, "Username is required")
                        && Validator.required(fullName, "Full name is required")
                        && Validator.required(password, "Password is required");
                if (ok && password.getText().length() < 6) {
                    Validator.matches(password, ".{6,}", "Password must be at least 6 characters");
                    return null;
                }
                return ok ? bt : null;
            }
            return bt;
        });

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                UserDAO dao = new UserDAO();
                if (dao.createUser(username.getText().trim(), fullName.getText().trim(),
                        password.getText(), role.getValue())) {
                    Toast.success(MainApplication.primaryStage, "User created: " + username.getText().trim());
                    loadAll();
                } else {
                    Toast.warning(MainApplication.primaryStage, "Username already exists: " + username.getText().trim());
                }
            } catch (SQLException e) {
                e.printStackTrace();
                Toast.error(MainApplication.primaryStage, "Could not create user: " + e.getMessage());
            }
        }
    }

    @FXML
    private void onResetPassword() {
        User selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Toast.warning(MainApplication.primaryStage, "Select a user to reset their password.");
            return;
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.initOwner(MainApplication.primaryStage);
        dialog.setTitle("Reset Password");
        dialog.setHeaderText("New password for " + selected.getUsername());

        PasswordField password = new PasswordField();
        password.setPromptText("Min. 6 characters");
        GridPane grid = dialogGrid(row("New Password", password));
        dialog.getDialogPane().setContent(grid);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(bt -> {
            if (bt == ButtonType.OK) {
                return Validator.matches(password, ".{6,}", "Password must be at least 6 characters") ? bt : null;
            }
            return bt;
        });

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                new UserDAO().changePassword(selected.getUsername(), password.getText());
                Toast.success(MainApplication.primaryStage, "Password updated for " + selected.getUsername());
            } catch (SQLException e) {
                e.printStackTrace();
                Toast.error(MainApplication.primaryStage, "Could not reset password: " + e.getMessage());
            }
        }
    }

    @FXML
    private void onDelete() {
        User selected = table.getSelectionModel().getSelectedItem();
        if (selected == null) {
            Toast.warning(MainApplication.primaryStage, "Select a user to delete first.");
            return;
        }
        if (Session.currentUser != null && Session.currentUser.getUsername().equals(selected.getUsername())) {
            Toast.error(MainApplication.primaryStage, "You cannot delete the account you are signed in with.");
            return;
        }
        if ("ADMIN".equals(selected.getRole())) {
            try {
                if (new UserDAO().countAdmins() <= 1) {
                    Toast.error(MainApplication.primaryStage, "Cannot delete the last ADMIN account.");
                    return;
                }
            } catch (SQLException e) {
                e.printStackTrace();
            }
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.initOwner(MainApplication.primaryStage);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText("Delete user " + selected.getUsername() + "?");
        alert.setContentText("They will no longer be able to sign in. This cannot be undone.");
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                new UserDAO().delete(selected.getId());
                Toast.success(MainApplication.primaryStage, "User deleted: " + selected.getUsername());
                loadAll();
            } catch (SQLException e) {
                e.printStackTrace();
                Toast.error(MainApplication.primaryStage, "Could not delete user: " + e.getMessage());
            }
        }
    }

    private static GridPane dialogGrid(HBox... rows) {
        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);
        grid.setPadding(new Insets(10));
        for (int i = 0; i < rows.length; i++) {
            grid.add(rows[i], 0, i);
        }
        return grid;
    }

    private static HBox row(String label, javafx.scene.layout.Region input) {
        Label l = new Label(label);
        l.getStyleClass().add("field-label");
        l.setMinWidth(110);
        input.setPrefWidth(260);
        return new HBox(10, l, input);
    }
}
