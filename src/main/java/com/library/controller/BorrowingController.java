package com.library.controller;

import com.library.dao.BookDAO;
import com.library.dao.BorrowingDAO;
import com.library.dao.UserDAO;
import com.library.models.Book;
import com.library.models.BorrowingRecord;
import com.library.models.User;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import java.sql.SQLException;
import java.util.Optional;

public class BorrowingController extends BaseController {

    @FXML private TableView<BorrowingRecord> borrowingsTable;
    @FXML private TableColumn<BorrowingRecord, Integer> colBorrowId;
    @FXML private TableColumn<BorrowingRecord, String> colUserName;
    @FXML private TableColumn<BorrowingRecord, String> colBookTitle;
    @FXML private TableColumn<BorrowingRecord, String> colBorrowDate;
    @FXML private TableColumn<BorrowingRecord, String> colDueDate;
    @FXML private TableColumn<BorrowingRecord, String> colStatus;
    @FXML private TableColumn<BorrowingRecord, String> colFineAmount;
    @FXML private TableColumn<BorrowingRecord, Void> colActions;

    private final BorrowingDAO borrowingDAO = new BorrowingDAO();
    private final BookDAO bookDAO = new BookDAO();
    private final UserDAO userDAO = new UserDAO();
    private ObservableList<BorrowingRecord> borrowingList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupTableColumns();
        setupActionButtons();
        loadBorrowings();
    }

    private void setupTableColumns() {
        colBorrowId.setCellValueFactory(new PropertyValueFactory<>("borrowId"));
        colUserName.setCellValueFactory(new PropertyValueFactory<>("userName"));
        colBookTitle.setCellValueFactory(new PropertyValueFactory<>("bookTitle"));
        colBorrowDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getBorrowDate().toString()));
        colDueDate.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDueDate().toString()));
        colStatus.setCellValueFactory(new PropertyValueFactory<>("status"));
        colFineAmount.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFineAmount().toString()));
    }

    private void setupActionButtons() {
        colActions.setCellFactory(param -> new TableCell<>() {
            private final Button returnBtn = new Button("Return");
            {
                returnBtn.getStyleClass().add("primary-button");
                returnBtn.setOnAction(e -> {
                    BorrowingRecord record = getTableView().getItems().get(getIndex());
                    handleReturnBook(record);
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : returnBtn);
            }
        });
    }

    private void loadBorrowings() {
        try {
            borrowingList.setAll(borrowingDAO.getActiveBorrowings());
            borrowingsTable.setItems(borrowingList);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to load borrowings: " + e.getMessage());
        }
    }

    @FXML
    private void handleBorrow() {
        // Dialog to borrow a book (admin version)
        Dialog<BorrowingRecord> dialog = new Dialog<>();
        dialog.setTitle("Borrow Book");
        dialog.setHeaderText("Select user and book");

        ButtonType borrowButton = new ButtonType("Borrow", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(borrowButton, ButtonType.CANCEL);

        javafx.scene.layout.GridPane grid = new javafx.scene.layout.GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));

        ComboBox<User> userCombo = new ComboBox<>();
        ComboBox<Book> bookCombo = new ComboBox<>();
        TextField daysField = new TextField("14");

        try {
            userCombo.getItems().addAll(userDAO.getAllUsers());
            bookCombo.getItems().addAll(bookDAO.getAvailableBooks());
        } catch (SQLException e) {
            e.printStackTrace();
        }

        grid.add(new Label("User:"), 0, 0);
        grid.add(userCombo, 1, 0);
        grid.add(new Label("Book:"), 0, 1);
        grid.add(bookCombo, 1, 1);
        grid.add(new Label("Loan Duration (days):"), 0, 2);
        grid.add(daysField, 1, 2);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(button -> {
            if (button == borrowButton && userCombo.getValue() != null && bookCombo.getValue() != null) {
                BorrowingRecord record = new BorrowingRecord();
                record.setUserId(userCombo.getValue().getUserId());
                record.setBookId(bookCombo.getValue().getBookId());
                record.setNotes(daysField.getText());
                return record;
            }
            return null;
        });

        Optional<BorrowingRecord> result = dialog.showAndWait();
        result.ifPresent(record -> {
            try {
                int days = Integer.parseInt(record.getNotes());
                boolean success = borrowingDAO.borrowBook(record.getUserId(), record.getBookId(), currentUser.getUserId(), days);
                if (success) {
                    loadBorrowings();
                    showAlert(Alert.AlertType.INFORMATION, "Success", "Book borrowed successfully.");
                } else {
                    showAlert(Alert.AlertType.ERROR, "Error", "Cannot borrow book (unavailable or limit reached).");
                }
            } catch (Exception e) {
                showAlert(Alert.AlertType.ERROR, "Error", "Failed to borrow: " + e.getMessage());
            }
        });
    }

    private void handleReturnBook(BorrowingRecord record) {
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Return Book");
        confirm.setHeaderText("Return Book");
        confirm.setContentText("Return '" + record.getBookTitle() + "' borrowed by " + record.getUserName() + "?");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                java.math.BigDecimal fine = borrowingDAO.returnBook(record.getBorrowId(), currentUser.getUserId());
                if (fine.compareTo(java.math.BigDecimal.ZERO) > 0) {
                    showAlert(Alert.AlertType.WARNING, "Fine Applied", "Late return! Fine: KES " + fine);
                } else {
                    showAlert(Alert.AlertType.INFORMATION, "Success", "Book returned successfully.");
                }
                loadBorrowings();
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Error", "Return failed: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleRefresh() {
        loadBorrowings();
    }
}