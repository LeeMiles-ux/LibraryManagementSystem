package com.library.controller;

import com.library.dao.BorrowingDAO;
import com.library.models.BorrowingRecord;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import java.sql.SQLException;

public class MyBorrowingsController extends BaseController {

    @FXML private TableView<BorrowingRecord> borrowingsTable;
    @FXML private TableColumn<BorrowingRecord, String> colTitle;
    @FXML private TableColumn<BorrowingRecord, String> colBorrowDate;
    @FXML private TableColumn<BorrowingRecord, String> colDueDate;
    @FXML private TableColumn<BorrowingRecord, String> colStatus;
    @FXML private TableColumn<BorrowingRecord, String> colFine;

    private final BorrowingDAO borrowingDAO = new BorrowingDAO();

    @FXML
    public void initialize() {
        colTitle.setCellValueFactory(new PropertyValueFactory<>("bookTitle"));
        colBorrowDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBorrowDate().toString()));
        colDueDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDueDate().toString()));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colFine.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFineAmount().toString()));
    }

    @Override
    public void setCurrentUser(com.library.models.User user) {
        super.setCurrentUser(user);
        loadBorrowings();
    }

    private void loadBorrowings() {
        try {
            var records = borrowingDAO.getBorrowingsByUser(currentUser.getUserId());
            borrowingsTable.setItems(FXCollections.observableArrayList(records));
        } catch (SQLException e) {
            showAlert(javafx.scene.control.Alert.AlertType.ERROR, "Error", e.getMessage());
        }
    }
}