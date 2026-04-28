package com.library.controller;   // Make sure this matches your folder structure

import com.library.models.User;
import javafx.scene.control.Alert;   // Correct import (no "mv")

public abstract class BaseController {
    protected User currentUser;

    public void setCurrentUser(User user) {
        this.currentUser = user;
    }

    protected void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}