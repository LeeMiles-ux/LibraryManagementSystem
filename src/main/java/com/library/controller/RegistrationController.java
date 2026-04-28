package com.library.controller;

import com.library.dao.UserDAO;
import com.library.models.User;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import java.io.IOException;
import java.sql.SQLException;
import java.util.regex.Pattern;

public class RegistrationController {

    @FXML private TextField fullNameField, usernameField, emailField, phoneField;
    @FXML private TextArea addressArea;
    @FXML private PasswordField passwordField, confirmField;
    @FXML private Label fullNameError, usernameError, emailError, matchError, passwordStrengthLabel;
    @FXML private ProgressBar strengthMeter;

    private final UserDAO userDAO = new UserDAO();
    private Stage primaryStage;

    @FXML
    public void initialize() {
        // Real-time validation listeners
        fullNameField.textProperty().addListener((obs, old, val) -> validateFullName());
        usernameField.textProperty().addListener((obs, old, val) -> validateUsername());
        emailField.textProperty().addListener((obs, old, val) -> validateEmail());
        passwordField.textProperty().addListener((obs, old, val) -> {
            validatePasswordStrength();
            validatePasswordMatch();
        });
        confirmField.textProperty().addListener((obs, old, val) -> validatePasswordMatch());
    }

    private void validateFullName() {
        String name = fullNameField.getText().trim();
        if (name.isEmpty()) {
            fullNameError.setText("Full name required");
            return;
        }
        if (name.length() < 3) {
            fullNameError.setText("At least 3 characters");
        } else {
            fullNameError.setText("");
        }
    }

    private void validateUsername() {
        String user = usernameField.getText().trim();
        if (user.isEmpty()) {
            usernameError.setText("Username required");
            return;
        }
        if (user.length() < 3) {
            usernameError.setText("Min 3 characters");
        } else if (!Pattern.matches("^[a-zA-Z0-9_]+$", user)) {
            usernameError.setText("Only letters, numbers, _");
        } else {
            usernameError.setText("");
        }
    }

    private void validateEmail() {
        String email = emailField.getText().trim();
        if (email.isEmpty()) {
            emailError.setText("Email required");
            return;
        }
        String emailRegex = "^[A-Za-z0-9+_.-]+@(.+)$";
        if (!Pattern.matches(emailRegex, email)) {
            emailError.setText("Invalid email format");
        } else {
            emailError.setText("");
        }
    }

    private void validatePasswordStrength() {
        String pwd = passwordField.getText();
        int score = 0;
        if (pwd.length() >= 8) score++;
        if (pwd.length() >= 12) score++;
        if (Pattern.compile("[A-Z]").matcher(pwd).find()) score++;
        if (Pattern.compile("[a-z]").matcher(pwd).find()) score++;
        if (Pattern.compile("[0-9]").matcher(pwd).find()) score++;
        if (Pattern.compile("[^a-zA-Z0-9]").matcher(pwd).find()) score++;

        double strength = score / 6.0;
        strengthMeter.setProgress(strength);

        if (pwd.isEmpty()) {
            passwordStrengthLabel.setText("");
            strengthMeter.setProgress(0);
        } else if (strength < 0.3) {
            passwordStrengthLabel.setText("Weak");
            passwordStrengthLabel.setTextFill(Color.RED);
            strengthMeter.setStyle("-fx-accent: #e74c3c;");
        } else if (strength < 0.6) {
            passwordStrengthLabel.setText("Medium");
            passwordStrengthLabel.setTextFill(Color.ORANGE);
            strengthMeter.setStyle("-fx-accent: #f39c12;");
        } else {
            passwordStrengthLabel.setText("Strong");
            passwordStrengthLabel.setTextFill(Color.GREEN);
            strengthMeter.setStyle("-fx-accent: #27ae60;");
        }
    }

    private void validatePasswordMatch() {
        String pwd = passwordField.getText();
        String confirm = confirmField.getText();
        if (!pwd.equals(confirm)) {
            matchError.setText("Passwords do not match");
        } else {
            matchError.setText("");
        }
    }

    private boolean isFormValid() {
        validateFullName();
        validateUsername();
        validateEmail();
        validatePasswordStrength();
        validatePasswordMatch();
        return fullNameError.getText().isEmpty() && usernameError.getText().isEmpty() &&
                emailError.getText().isEmpty() && matchError.getText().isEmpty() &&
                !passwordField.getText().isEmpty();
    }

    @FXML
    private void handleRegister() {
        if (!isFormValid()) {
            showAlert(Alert.AlertType.ERROR, "Validation Error", "Please fix the errors before submitting.");
            return;
        }

        User user = new User();
        user.setFullName(fullNameField.getText().trim());
        user.setUsername(usernameField.getText().trim());
        user.setEmail(emailField.getText().trim());
        user.setPhone(phoneField.getText().trim());
        user.setAddress(addressArea.getText().trim());
        user.setRole("MEMBER");

        try {
            boolean success = userDAO.registerUser(user, passwordField.getText());
            if (success) {
                showAlert(Alert.AlertType.INFORMATION, "Registration Successful",
                        "Account created! You can now log in.");
                handleCancel(); // Close registration window
            } else {
                showAlert(Alert.AlertType.ERROR, "Registration Failed",
                        "Username or email may already exist.");
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        Stage stage = (Stage) fullNameField.getScene().getWindow();
        stage.close();
    }

    @FXML
    private void handleLoginLink() {
        handleCancel(); // Close registration, then show login (caller should handle)
        // We'll let the login controller re-show itself if needed.
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}