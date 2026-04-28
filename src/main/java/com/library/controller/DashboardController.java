package com.library.controller;

import com.library.models.User;
import com.library.utils.ImageController;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;

public class DashboardController {

    @FXML private Label userNameLabel;
    @FXML private ImageView sidebarLogo;
    @FXML private StackPane contentArea;
    @FXML private VBox sidebarMenu;

    private User currentUser;

    @FXML
    public void initialize() {
        ImageController.setImageViewImage(sidebarLogo, "logo.png");
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
        userNameLabel.setText("Welcome, " + user.getFullName() + " (" + user.getRole() + ")");
        buildRoleBasedMenu();
        showDashboardHome();
    }

    private void buildRoleBasedMenu() {
        sidebarMenu.getChildren().clear();

        // Common menu items
        addMenuButton("🏠 Dashboard", this::showDashboardHome);
        addMenuButton("📚 Browse Books", this::showBooksPanel);

        if (currentUser.isAdmin()) {
            addMenuButton("👥 Manage Users", this::showUsersPanel);
            addMenuButton("📖 Borrow/Return (Admin)", this::showBorrowingPanel);
            addMenuButton("📊 Reports", this::showReportsPanel);
            addMenuButton("⚙️ System Settings", this::showSettingsPanel);
            addMenuButton("📋 Audit Logs", this::showAuditLogsPanel);
        } else {
            addMenuButton("🛒 My Cart", this::showCartPanel);
            addMenuButton("📖 My Borrowings", this::showMyBorrowings);
            addMenuButton("👤 My Profile", this::showProfilePanel);
        }

        addMenuButton("❓ Help", this::showHelp);

        // Spacer
        javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
        VBox.setVgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        sidebarMenu.getChildren().add(spacer);

        // Logout button - use a lambda that calls the method with null (ActionEvent not needed for menu)
        Button logoutBtn = new Button("🚪 Logout");
        logoutBtn.getStyleClass().add("sidebar-button");
        logoutBtn.setOnAction(e -> handleLogout(null));
        logoutBtn.setMaxWidth(Double.MAX_VALUE);
        sidebarMenu.getChildren().add(logoutBtn);
    }

    private void addMenuButton(String text, Runnable action) {
        Button btn = new Button(text);
        btn.getStyleClass().add("sidebar-button");
        btn.setOnAction(e -> action.run());
        btn.setMaxWidth(Double.MAX_VALUE);
        sidebarMenu.getChildren().add(btn);
    }

    // ==================== Navigation Methods ====================
    private void showDashboardHome() { loadView("/fxml/DashboardHome.fxml"); }
    private void showBooksPanel() { loadView("/fxml/BooksView.fxml"); }
    private void showUsersPanel() { if (currentUser.isAdmin()) loadView("/fxml/UsersView.fxml"); }
    private void showBorrowingPanel() { if (currentUser.isAdmin()) loadView("/fxml/BorrowingView.fxml"); }
    private void showReportsPanel() { if (currentUser.isAdmin()) loadView("/fxml/ReportsView.fxml"); }
    private void showSettingsPanel() { if (currentUser.isAdmin()) loadView("/fxml/SettingsView.fxml"); }
    private void showAuditLogsPanel() { if (currentUser.isAdmin()) loadView("/fxml/AuditLogsView.fxml"); }
    private void showCartPanel() { loadView("/fxml/CartView.fxml"); }
    private void showMyBorrowings() { loadView("/fxml/MyBorrowingsView.fxml"); }
    private void showProfilePanel() { loadView("/fxml/ProfileView.fxml"); }
    private void showHelp() { loadView("/fxml/HelpView.fxml"); }

    // ==================== Logout Method (with ActionEvent for FXML button) ====================
    @FXML
    public void handleLogout(ActionEvent event) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/fxml/LoginView.fxml"));
            Parent root = loader.load();
            Stage stage;
            if (event != null) {
                stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
            } else {
                stage = (Stage) userNameLabel.getScene().getWindow();
            }
            stage.setScene(new Scene(root, 900, 600));
            stage.setTitle("Library Management System - Login");
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void loadView(String fxmlPath) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlPath));
            Parent view = loader.load();
            Object controller = loader.getController();
            if (controller instanceof BaseController) {
                ((BaseController) controller).setCurrentUser(currentUser);
            }
            contentArea.getChildren().clear();
            contentArea.getChildren().add(view);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}