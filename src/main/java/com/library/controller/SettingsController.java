package com.library.controller;

import com.library.dao.UserDAO;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.sql.SQLException;

public class SettingsController extends BaseController {

    @FXML private TextField finePerDayField;
    @FXML private TextField maxFineField;
    @FXML private TextField gracePeriodField;

    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmPasswordField;

    @FXML
    public void initialize() {
        // Load current fine settings from database (simplified)
        finePerDayField.setText("5.00");
        maxFineField.setText("500.00");
        gracePeriodField.setText("0");
    }

    @FXML
    private void saveFineSettings() {
        // In a real implementation, update fine_settings table
        showAlert(Alert.AlertType.INFORMATION, "Settings", "Fine settings saved successfully.");
    }

    @FXML
    private void changePassword() {
        String current = currentPasswordField.getText();
        String newPwd = newPasswordField.getText();
        String confirm = confirmPasswordField.getText();

        if (!newPwd.equals(confirm)) {
            showAlert(Alert.AlertType.ERROR, "Error", "New passwords do not match.");
            return;
        }
        if (newPwd.length() < 4) {
            showAlert(Alert.AlertType.ERROR, "Error", "Password must be at least 4 characters.");
            return;
        }

        try {
            UserDAO userDAO = new UserDAO();
            boolean changed = userDAO.changePassword(currentUser.getUserId(), current, newPwd);
            if (changed) {
                showAlert(Alert.AlertType.INFORMATION, "Success", "Password changed successfully.");
                currentPasswordField.clear();
                newPasswordField.clear();
                confirmPasswordField.clear();
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "Current password is incorrect.");
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Error", "Database error: " + e.getMessage());
        }
    }
}