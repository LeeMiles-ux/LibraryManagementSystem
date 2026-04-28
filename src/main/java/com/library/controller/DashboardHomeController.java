package com.library.controller;

import com.library.dao.BookDAO;
import com.library.dao.BorrowingDAO;
import com.library.dao.UserDAO;
import com.library.models.BorrowingRecord;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public class DashboardHomeController extends BaseController {

    @FXML private Label totalBooksLabel;
    @FXML private Label activeMembersLabel;
    @FXML private Label borrowedBooksLabel;
    @FXML private Label overdueBooksLabel;
    @FXML private Label currentDateLabel;

    @FXML private TableView<BorrowingRecord> recentBorrowingsTable;
    @FXML private TableColumn<BorrowingRecord, String> colUser;
    @FXML private TableColumn<BorrowingRecord, String> colBook;
    @FXML private TableColumn<BorrowingRecord, String> colBorrowDate;
    @FXML private TableColumn<BorrowingRecord, String> colDueDate;

    private final BookDAO bookDAO = new BookDAO();
    private final UserDAO userDAO = new UserDAO();
    private final BorrowingDAO borrowingDAO = new BorrowingDAO();

    @FXML
    public void initialize() {
        currentDateLabel.setText(LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy")));
        setupTableColumns();
        loadStatistics();
        loadRecentBorrowings();
    }

    private void setupTableColumns() {
        colUser.setCellValueFactory(new PropertyValueFactory<>("userName"));
        colBook.setCellValueFactory(new PropertyValueFactory<>("bookTitle"));
        colBorrowDate.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getBorrowDate().toString()));
        colDueDate.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getDueDate().toString()));
    }

    private void loadStatistics() {
        try {
            int totalBooks = bookDAO.getAllBooks().size();
            int activeMembers = userDAO.getAllUsers().size();
            int borrowedBooks = borrowingDAO.getActiveBorrowings().size();
            int overdueBooks = borrowingDAO.getOverdueBorrowings().size();

            totalBooksLabel.setText(String.valueOf(totalBooks));
            activeMembersLabel.setText(String.valueOf(activeMembers));
            borrowedBooksLabel.setText(String.valueOf(borrowedBooks));
            overdueBooksLabel.setText(String.valueOf(overdueBooks));
        } catch (SQLException e) {
            showAlert(javafx.scene.control.Alert.AlertType.ERROR, "Error", "Failed to load statistics: " + e.getMessage());
        }
    }

    private void loadRecentBorrowings() {
        try {
            var recent = borrowingDAO.getAllBorrowingRecords().stream()
                    .limit(5)
                    .collect(java.util.stream.Collectors.toList());
            recentBorrowingsTable.setItems(FXCollections.observableArrayList(recent));
        } catch (SQLException e) {
            // Silently fail – table stays empty
        }
    }
}