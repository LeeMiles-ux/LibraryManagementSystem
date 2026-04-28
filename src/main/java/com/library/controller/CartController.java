package com.library.controller;

import com.library.dao.BookDAO;
import com.library.dao.BorrowingDAO;
import com.library.models.Book;
import com.library.models.CartItem;
import com.library.utils.CartManager;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;

public class CartController extends BaseController {

    @FXML private TableView<CartItem> cartTable;
    @FXML private TableColumn<CartItem, String> colTitle;
    @FXML private TableColumn<CartItem, String> colAuthor;
    @FXML private TableColumn<CartItem, Integer> colQuantity;
    @FXML private TableColumn<CartItem, Void> colActions;
    @FXML private Label totalLabel;

    private final CartManager cart = CartManager.getInstance();
    private final BorrowingDAO borrowingDAO = new BorrowingDAO();
    private final BookDAO bookDAO = new BookDAO();
    private ObservableList<CartItem> cartItems = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        colTitle.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getBook().getTitle()));
        colAuthor.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getBook().getAuthor()));
        colQuantity.setCellValueFactory(cellData -> new SimpleIntegerProperty(cellData.getValue().getQuantity()).asObject());

        colActions.setCellFactory(param -> new TableCell<>() {
            private final Button removeBtn = new Button("Remove");
            {
                removeBtn.getStyleClass().add("danger-button");
                removeBtn.setOnAction(e -> {
                    CartItem item = getTableView().getItems().get(getIndex());
                    cart.removeBook(item.getBook().getBookId());
                    loadCart();
                });
            }
            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : removeBtn);
            }
        });

        loadCart();
    }

    private void loadCart() {
        cartItems.setAll(cart.getItems());
        cartTable.setItems(cartItems);
        totalLabel.setText(String.valueOf(cart.getItemCount()));
    }

    @FXML
    private void handleClearCart() {
        cart.clearCart();
        loadCart();
    }

    @FXML
    private void handleCheckout() {
        if (cart.getItemCount() == 0) {
            showAlert(Alert.AlertType.WARNING, "Empty Cart", "No books in cart to borrow.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirm Borrowing");
        confirm.setHeaderText("Borrow " + cart.getItemCount() + " book(s)");
        confirm.setContentText("Each book will be borrowed for 14 days. Continue?");

        if (confirm.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK) {
            try {
                boolean allSuccess = true;
                for (CartItem item : cart.getItems()) {
                    Book book = item.getBook();
                    boolean success = borrowingDAO.borrowBook(currentUser.getUserId(), book.getBookId(), currentUser.getUserId(), 14);
                    if (!success) {
                        allSuccess = false;
                        showAlert(Alert.AlertType.ERROR, "Borrow Failed", "Book '" + book.getTitle() + "' is unavailable.");
                        break;
                    }
                }
                if (allSuccess) {
                    cart.clearCart();
                    loadCart();
                    showAlert(Alert.AlertType.INFORMATION, "Success", "All books borrowed successfully!");
                }
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Error", "Database error: " + e.getMessage());
            }
        }
    }
}