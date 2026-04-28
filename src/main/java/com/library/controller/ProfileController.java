package com.library.controller;

import com.library.dao.BorrowingDAO;
import com.library.dao.UserDAO;
import com.library.models.User;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ProfileController extends BaseController {

    @FXML private Label fullNameLabel, usernameLabel, emailLabel, phoneLabel, addressLabel;
    @FXML private Label roleLabel, memberSinceLabel, avatarLabel;
    @FXML private Label booksBorrowedLabel, finesLabel, currentlyBorrowedLabel;
    @FXML private TextField usernameField, emailField, phoneField;
    @FXML private TextArea addressArea;
    @FXML private HBox editButtons;
    @FXML private PasswordField currentPasswordField, newPasswordField, confirmPasswordField;
    @FXML private Label passwordMessage;

    private final UserDAO userDAO = new UserDAO();
    private final BorrowingDAO borrowingDAO = new BorrowingDAO();
    private boolean editMode = false;

    @Override
    public void setCurrentUser(User user) {
        super.setCurrentUser(user);
        loadProfile();
        loadStatistics();
    }

    private void loadProfile() {
        fullNameLabel.setText(currentUser.getFullName());
        usernameLabel.setText(currentUser.getUsername());
        emailLabel.setText(currentUser.getEmail());
        phoneLabel.setText(currentUser.getPhone() != null ? currentUser.getPhone() : "Not provided");
        addressLabel.setText(currentUser.getAddress() != null ? currentUser.getAddress() : "Not provided");
        roleLabel.setText(currentUser.getRole());

        // Format member since date
        Timestamp createdAt = currentUser.getCreatedAt();
        if (createdAt != null) {
            String formattedDate = createdAt.toString().substring(0, 10); // YYYY-MM-DD
            memberSinceLabel.setText("Member since: " + formattedDate);
        } else {
            memberSinceLabel.setText("New member");
        }

        // Set avatar initial (first letter of full name)
        String firstLetter = currentUser.getFullName().isEmpty() ? "👤" : currentUser.getFullName().substring(0, 1).toUpperCase();
        avatarLabel.setText(firstLetter);

        // Set form fields for editing
        usernameField.setText(currentUser.getUsername());
        emailField.setText(currentUser.getEmail());
        phoneField.setText(currentUser.getPhone());
        addressArea.setText(currentUser.getAddress());
    }

    private void loadStatistics() {
        try {
            // Get borrowed books count
            var borrowings = borrowingDAO.getBorrowingsByUser(currentUser.getUserId());
            int totalBorrowed = borrowings.size();
            int currentBorrowed = (int) borrowings.stream().filter(b -> "BORROWED".equals(b.getStatus())).count();
            BigDecimal totalFines = borrowings.stream()
                    .map(b -> b.getFineAmount() != null ? b.getFineAmount() : BigDecimal.ZERO)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            booksBorrowedLabel.setText(String.valueOf(totalBorrowed));
            currentlyBorrowedLabel.setText(String.valueOf(currentBorrowed));
            finesLabel.setText("KES " + totalFines.toString());
        } catch (SQLException e) {
            booksBorrowedLabel.setText("Error");
            finesLabel.setText("KES 0.00");
            currentlyBorrowedLabel.setText("0");
        }
    }

    @FXML
    private void toggleEditMode() {
        editMode = !editMode;
        boolean isEditing = editMode;

        // Toggle visibility
        usernameLabel.setVisible(!isEditing);
        usernameLabel.setManaged(!isEditing);
        usernameField.setVisible(isEditing);
        usernameField.setManaged(isEditing);

        emailLabel.setVisible(!isEditing);
        emailLabel.setManaged(!isEditing);
        emailField.setVisible(isEditing);
        emailField.setManaged(isEditing);

        phoneLabel.setVisible(!isEditing);
        phoneLabel.setManaged(!isEditing);
        phoneField.setVisible(isEditing);
        phoneField.setManaged(isEditing);

        addressLabel.setVisible(!isEditing);
        addressLabel.setManaged(!isEditing);
        addressArea.setVisible(isEditing);
        addressArea.setManaged(isEditing);

        editButtons.setVisible(isEditing);
        editButtons.setManaged(isEditing);
    }

    @FXML
    private void saveProfile() {
        // Validate
        if (emailField.getText().trim().isEmpty()) {
            showAlert(Alert.AlertType.ERROR, "Validation Error", "Email cannot be empty.");
            return;
        }

        // Update user object
        currentUser.setUsername(usernameField.getText().trim());
        currentUser.setEmail(emailField.getText().trim());
        currentUser.setPhone(phoneField.getText().trim());
        currentUser.setAddress(addressArea.getText().trim());

        try {
            boolean success = userDAO.updateUser(currentUser);
            if (success) {
                showAlert(Alert.AlertType.INFORMATION, "Success", "Profile updated successfully.");
                loadProfile(); // Refresh labels
                toggleEditMode(); // Exit edit mode
            } else {
                showAlert(Alert.AlertType.ERROR, "Error", "Failed to update profile.");
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", e.getMessage());
        }
    }

    @FXML
    private void cancelEdit() {
        // Revert fields to original values
        usernameField.setText(currentUser.getUsername());
        emailField.setText(currentUser.getEmail());
        phoneField.setText(currentUser.getPhone());
        addressArea.setText(currentUser.getAddress());
        toggleEditMode();
    }

    @FXML
    private void changePassword() {
        String currentPwd = currentPasswordField.getText();
        String newPwd = newPasswordField.getText();
        String confirmPwd = confirmPasswordField.getText();

        if (currentPwd.isEmpty() || newPwd.isEmpty() || confirmPwd.isEmpty()) {
            passwordMessage.setText("All password fields are required.");
            return;
        }

        if (!newPwd.equals(confirmPwd)) {
            passwordMessage.setText("New passwords do not match.");
            return;
        }

        if (newPwd.length() < 4) {
            passwordMessage.setText("Password must be at least 4 characters.");
            return;
        }

        try {
            boolean changed = userDAO.changePassword(currentUser.getUserId(), currentPwd, newPwd);
            if (changed) {
                passwordMessage.setText("");
                showAlert(Alert.AlertType.INFORMATION, "Success", "Password changed successfully.");
                currentPasswordField.clear();
                newPasswordField.clear();
                confirmPasswordField.clear();
            } else {
                passwordMessage.setText("Current password is incorrect.");
            }
        } catch (SQLException e) {
            passwordMessage.setText("Database error: " + e.getMessage());
        }
    }
}