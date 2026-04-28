package com.library.controller;

import com.library.dao.UserDAO;
import com.library.models.User;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;      // <-- ADDED

import java.sql.SQLException;
import java.util.Optional;

public class UsersController extends BaseController {

    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, Integer> colUserId;
    @FXML private TableColumn<User, String> colUsername;
    @FXML private TableColumn<User, String> colFullName;
    @FXML private TableColumn<User, String> colEmail;
    @FXML private TableColumn<User, String> colRole;
    @FXML private TableColumn<User, String> colStatus;
    @FXML private TableColumn<User, Void> colActions;

    private final UserDAO userDAO = new UserDAO();
    private ObservableList<User> userList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupTableColumns();
        setupActionButtons();
        loadUsers();
    }

    private void setupTableColumns() {
        colUserId.setCellValueFactory(new PropertyValueFactory<>("userId"));
        colUsername.setCellValueFactory(new PropertyValueFactory<>("username"));
        colFullName.setCellValueFactory(new PropertyValueFactory<>("fullName"));
        colEmail.setCellValueFactory(new PropertyValueFactory<>("email"));
        colRole.setCellValueFactory(new PropertyValueFactory<>("role"));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
    }

    private void setupActionButtons() {
        colActions.setCellFactory(param -> new TableCell<>() {
            private final Button editBtn = new Button("Edit");
            private final Button suspendBtn = new Button("Suspend");
            private final HBox pane = new HBox(5, editBtn, suspendBtn);

            {
                editBtn.getStyleClass().add("primary-button");
                suspendBtn.getStyleClass().add("danger-button");

                editBtn.setOnAction(event -> {
                    User user = getTableView().getItems().get(getIndex());
                    handleEditUser(user);
                });

                suspendBtn.setOnAction(event -> {
                    User user = getTableView().getItems().get(getIndex());
                    handleSuspendUser(user);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : pane);
            }
        });
    }

    private void loadUsers() {
        try {
            userList.setAll(userDAO.getAllUsers());
            usersTable.setItems(userList);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to load users: " + e.getMessage());
        }
    }

    @FXML
    private void handleAddUser() {
        Dialog<User> dialog = new Dialog<>();
        dialog.setTitle("Add New User");
        dialog.setHeaderText("Enter user details");

        ButtonType saveButton = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButton, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));

        TextField usernameField = new TextField();
        TextField fullNameField = new TextField();
        TextField emailField = new TextField();
        PasswordField passwordField = new PasswordField();
        ComboBox<String> roleBox = new ComboBox<>();
        roleBox.getItems().addAll("MEMBER", "LIBRARIAN", "ADMIN");

        grid.add(new Label("Username:"), 0, 0);
        grid.add(usernameField, 1, 0);
        grid.add(new Label("Full Name:"), 0, 1);
        grid.add(fullNameField, 1, 1);
        grid.add(new Label("Email:"), 0, 2);
        grid.add(emailField, 1, 2);
        grid.add(new Label("Password:"), 0, 3);
        grid.add(passwordField, 1, 3);
        grid.add(new Label("Role:"), 0, 4);
        grid.add(roleBox, 1, 4);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(button -> {
            if (button == saveButton) {
                User user = new User();
                user.setUsername(usernameField.getText());
                user.setFullName(fullNameField.getText());
                user.setEmail(emailField.getText());
                user.setRole(roleBox.getValue() != null ? roleBox.getValue() : "MEMBER");
                return user;
            }
            return null;
        });

        Optional<User> result = dialog.showAndWait();
        result.ifPresent(user -> {
            try {
                String plainPassword = passwordField.getText();
                if (plainPassword.isEmpty()) plainPassword = "password123";
                boolean success = userDAO.registerUser(user, plainPassword);
                if (success) {
                    loadUsers();
                    showAlert(Alert.AlertType.INFORMATION, "Success", "User added successfully.");
                }
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Error", "Failed to add user: " + e.getMessage());
            }
        });
    }

    private void handleEditUser(User user) {
        showAlert(Alert.AlertType.INFORMATION, "Edit User", "Edit functionality will be implemented.");
    }

    private void handleSuspendUser(User user) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Suspend");
        confirm.setHeaderText("Suspend User");
        confirm.setContentText("Are you sure you want to suspend " + user.getFullName() + "?");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                if (userDAO.suspendUser(user.getUserId())) {
                    loadUsers();
                    showAlert(Alert.AlertType.INFORMATION, "Success", "User suspended.");
                }
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Error", "Failed to suspend user: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleRefresh() {
        loadUsers();
    }
}