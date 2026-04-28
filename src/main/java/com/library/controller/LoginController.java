package com.library.controller;

import com.library.dao.AuditLogDAO;
import com.library.dao.UserDAO;
import com.library.models.User;
import com.library.utils.ImageController;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.sql.SQLException;

public class LoginController {

    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private ImageView logoImageView;

    private final UserDAO userDAO = new UserDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    @FXML
    public void initialize() {
        // Load logo with custom size for login screen
        ImageController.setLogoImage(logoImageView, "logo.png");
    }

    @FXML
    public void handleLogin(ActionEvent event) {
        String username = usernameField.getText().trim();
        String password = passwordField.getText();

        if (username.isEmpty() || password.isEmpty()) {
            errorLabel.setText("Please enter both username and password");
            return;
        }

        try {
            User user = userDAO.authenticateUser(username, password);
            if (user != null && user.isActive()) {
                String ipAddress;
                try {
                    ipAddress = InetAddress.getLocalHost().getHostAddress();
                } catch (UnknownHostException e) {
                    ipAddress = "unknown";
                }
                auditLogDAO.logAction(user.getUserId(), "LOGIN",
                        "User logged into the system", "User", user.getUserId(), ipAddress);

                loadDashboard(user, event);
            } else {
                errorLabel.setText("Invalid username or password");
            }
        } catch (SQLException | IOException e) {
            errorLabel.setText("System error. Please try again later.");
            e.printStackTrace();
        }
    }

    @FXML
    public void handleForgotPassword(ActionEvent event) {
        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Password Reset");
        dialog.setHeaderText("Reset Your Password");
        dialog.setContentText("Enter your email address:");
        dialog.showAndWait().ifPresent(email -> {
            showInfoAlert("Password Reset", "If the email exists, a reset link will be sent.");
        });
    }

    @FXML
    public void handleRegister(ActionEvent event) {
        openRegistrationWindow();
    }

    /**
     * Opens the modern registration window as a separate stage.
     */
    private void openRegistrationWindow() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/RegistrationView.fxml"));
            Parent root = loader.load();
            Stage stage = new Stage();
            stage.initStyle(StageStyle.DECORATED); // Use decorated window (has title bar)
            stage.setTitle("Create New Account");
            stage.setScene(new Scene(root, 650, 750));
            stage.setResizable(false);
            stage.showAndWait(); // Wait for registration to close before returning to login
        } catch (IOException e) {
            e.printStackTrace();
            showAlert(AlertType.ERROR, "Error", "Could not open registration form.\n" + e.getMessage());
        }
    }

    private void loadDashboard(User user, ActionEvent event) throws IOException {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/DashboardView.fxml"));
        Parent root = loader.load();
        DashboardController controller = loader.getController();
        controller.setCurrentUser(user);

        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.setScene(new Scene(root, 1280, 720));
        stage.setTitle("Library Management System - Dashboard");
        stage.setMaximized(true);
        stage.show();
    }

    private void showAlert(AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfoAlert(String title, String message) {
        showAlert(AlertType.INFORMATION, title, message);
    }
}