package com.library.controller;

import com.library.dao.BookDAO;
import com.library.dao.AuditLogDAO;
import com.library.models.Book;
import com.library.models.User;
import com.library.utils.CartManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.sql.SQLException;
import java.util.Optional;

public class BooksController extends BaseController {

    @FXML private TableView<Book> booksTable;
    @FXML private TableColumn<Book, Integer> colBookId;
    @FXML private TableColumn<Book, String> colIsbn;
    @FXML private TableColumn<Book, String> colTitle;
    @FXML private TableColumn<Book, String> colAuthor;
    @FXML private TableColumn<Book, String> colGenre;
    @FXML private TableColumn<Book, Integer> colTotalCopies;
    @FXML private TableColumn<Book, Integer> colAvailableCopies;
    @FXML private TableColumn<Book, String> colStatus;
    @FXML private TableColumn<Book, Void> colActions;
    @FXML private TextField searchField;

    private final BookDAO bookDAO = new BookDAO();
    private final AuditLogDAO auditLogDAO = new AuditLogDAO();
    private final CartManager cartManager = CartManager.getInstance();
    private ObservableList<Book> bookList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupTableColumns();
        loadBooks();
        searchField.textProperty().addListener((obs, oldVal, newVal) -> handleSearch());
    }

    @Override
    public void setCurrentUser(User user) {
        super.setCurrentUser(user);
        setupActionButtons(); // Re-create action buttons based on user role
    }

    private void setupTableColumns() {
        colBookId.setCellValueFactory(new PropertyValueFactory<>("bookId"));
        colIsbn.setCellValueFactory(new PropertyValueFactory<>("isbn"));
        colTitle.setCellValueFactory(new PropertyValueFactory<>("title"));
        colAuthor.setCellValueFactory(new PropertyValueFactory<>("author"));
        colGenre.setCellValueFactory(new PropertyValueFactory<>("genre"));
        colTotalCopies.setCellValueFactory(new PropertyValueFactory<>("totalCopies"));
        colAvailableCopies.setCellValueFactory(new PropertyValueFactory<>("availableCopies"));
        colStatus.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getStatus()));
    }

    private void setupActionButtons() {
        if (currentUser == null) return;

        // Admin or Librarian: Show Edit/Delete buttons
        if (currentUser.isAdmin() || currentUser.isLibrarian()) {
            colActions.setCellFactory(param -> new TableCell<>() {
                private final Button editBtn = new Button("Edit");
                private final Button deleteBtn = new Button("Delete");
                private final HBox pane = new HBox(5, editBtn, deleteBtn);

                {
                    editBtn.getStyleClass().add("primary-button");
                    deleteBtn.getStyleClass().add("danger-button");

                    editBtn.setOnAction(event -> {
                        Book book = getTableView().getItems().get(getIndex());
                        handleEditBook(book);
                    });

                    deleteBtn.setOnAction(event -> {
                        Book book = getTableView().getItems().get(getIndex());
                        handleDeleteBook(book);
                    });
                }

                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(empty ? null : pane);
                }
            });
        }
        // Member: Show "Add to Cart" button
        else if (currentUser.getRole().equals("MEMBER")) {
            colActions.setCellFactory(param -> new TableCell<>() {
                private final Button addToCartBtn = new Button("Add to Cart");
                {
                    addToCartBtn.getStyleClass().add("success-button");
                    addToCartBtn.setOnAction(event -> {
                        Book book = getTableView().getItems().get(getIndex());
                        handleAddToCart(book);
                    });
                }
                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(empty ? null : addToCartBtn);
                }
            });
        }
        else {
            // Fallback: no actions
            colActions.setCellFactory(param -> new TableCell<>() {
                @Override
                protected void updateItem(Void item, boolean empty) {
                    super.updateItem(item, empty);
                    setGraphic(null);
                }
            });
        }
    }

    private void handleAddToCart(Book book) {
        // Check if book is available
        if (book.getAvailableCopies() <= 0) {
            showAlert(Alert.AlertType.WARNING, "Cannot Add", "This book is currently unavailable.");
            return;
        }
        cartManager.addBook(book);
        showAlert(Alert.AlertType.INFORMATION, "Added to Cart",
                book.getTitle() + " has been added to your cart.\nClick 'My Cart' to borrow.");
    }

    // ------------------- Existing methods (loadBooks, handleSearch, etc.) -------------------
    private void loadBooks() {
        try {
            bookList.setAll(bookDAO.getAllBooks());
            booksTable.setItems(bookList);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to load books: " + e.getMessage());
        }
    }

    @FXML
    private void handleSearch() {
        String keyword = searchField.getText().trim();
        if (keyword.isEmpty()) {
            loadBooks();
            return;
        }
        try {
            bookList.setAll(bookDAO.searchBooks(keyword));
            booksTable.setItems(bookList);
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Error", "Search failed: " + e.getMessage());
        }
    }

    @FXML
    private void handleAddBook() {
        if (currentUser != null && (currentUser.isAdmin() || currentUser.isLibrarian())) {
            showBookDialog(null);
        } else {
            showAlert(Alert.AlertType.WARNING, "Access Denied", "You don't have permission to add books.");
        }
    }

    private void handleEditBook(Book book) {
        if (currentUser != null && (currentUser.isAdmin() || currentUser.isLibrarian())) {
            showBookDialog(book);
        }
    }

    private void handleDeleteBook(Book book) {
        if (currentUser != null && (currentUser.isAdmin() || currentUser.isLibrarian())) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Confirm Delete");
            confirm.setHeaderText("Delete Book");
            confirm.setContentText("Are you sure you want to delete '" + book.getTitle() + "'?");
            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                try {
                    if (bookDAO.deleteBook(book.getBookId())) {
                        String ipAddress;
                        try {
                            ipAddress = InetAddress.getLocalHost().getHostAddress();
                        } catch (UnknownHostException e) {
                            ipAddress = "unknown";
                        }
                        auditLogDAO.logAction(currentUser.getUserId(), "DELETE_BOOK",
                                "Deleted book: " + book.getTitle(), "Book", book.getBookId(), ipAddress);
                        loadBooks();
                        showAlert(Alert.AlertType.INFORMATION, "Success", "Book deleted successfully.");
                    } else {
                        showAlert(Alert.AlertType.ERROR, "Error", "Cannot delete book with active borrowings.");
                    }
                } catch (SQLException e) {
                    showAlert(Alert.AlertType.ERROR, "Error", "Delete failed: " + e.getMessage());
                }
            }
        }
    }

    private void showBookDialog(Book existingBook) {
        Dialog<Book> dialog = new Dialog<>();
        dialog.setTitle(existingBook == null ? "Add New Book" : "Edit Book");
        dialog.setHeaderText(existingBook == null ? "Enter book details" : "Update book information");

        ButtonType saveButtonType = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20, 150, 10, 10));

        TextField isbnField = new TextField();
        TextField titleField = new TextField();
        TextField authorField = new TextField();
        TextField publisherField = new TextField();
        TextField yearField = new TextField();
        TextField genreField = new TextField();
        TextField copiesField = new TextField();
        TextArea descriptionArea = new TextArea();
        descriptionArea.setPrefRowCount(3);

        if (existingBook != null) {
            isbnField.setText(existingBook.getIsbn());
            titleField.setText(existingBook.getTitle());
            authorField.setText(existingBook.getAuthor());
            publisherField.setText(existingBook.getPublisher());
            yearField.setText(String.valueOf(existingBook.getPublicationYear()));
            genreField.setText(existingBook.getGenre());
            copiesField.setText(String.valueOf(existingBook.getTotalCopies()));
            descriptionArea.setText(existingBook.getDescription());
        }

        grid.add(new Label("ISBN:"), 0, 0);
        grid.add(isbnField, 1, 0);
        grid.add(new Label("Title:*"), 0, 1);
        grid.add(titleField, 1, 1);
        grid.add(new Label("Author:*"), 0, 2);
        grid.add(authorField, 1, 2);
        grid.add(new Label("Publisher:"), 0, 3);
        grid.add(publisherField, 1, 3);
        grid.add(new Label("Year:"), 0, 4);
        grid.add(yearField, 1, 4);
        grid.add(new Label("Genre:"), 0, 5);
        grid.add(genreField, 1, 5);
        grid.add(new Label("Total Copies:*"), 0, 6);
        grid.add(copiesField, 1, 6);
        grid.add(new Label("Description:"), 0, 7);
        grid.add(descriptionArea, 1, 7);

        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(dialogButton -> {
            if (dialogButton == saveButtonType) {
                Book book = existingBook != null ? existingBook : new Book();
                book.setIsbn(isbnField.getText());
                book.setTitle(titleField.getText());
                book.setAuthor(authorField.getText());
                book.setPublisher(publisherField.getText());
                try {
                    book.setPublicationYear(Integer.parseInt(yearField.getText()));
                } catch (NumberFormatException e) {
                    book.setPublicationYear(0);
                }
                book.setGenre(genreField.getText());
                int copies = Integer.parseInt(copiesField.getText());
                book.setTotalCopies(copies);
                if (existingBook == null) {
                    book.setAvailableCopies(copies);
                }
                book.setDescription(descriptionArea.getText());
                book.setStatus("AVAILABLE");
                return book;
            }
            return null;
        });

        Optional<Book> result = dialog.showAndWait();
        result.ifPresent(book -> {
            try {
                boolean success;
                if (existingBook == null) {
                    success = bookDAO.addBook(book);
                    if (success) {
                        String ipAddress;
                        try {
                            ipAddress = InetAddress.getLocalHost().getHostAddress();
                        } catch (UnknownHostException e) {
                            ipAddress = "unknown";
                        }
                        auditLogDAO.logAction(currentUser.getUserId(), "ADD_BOOK",
                                "Added book: " + book.getTitle(), "Book", book.getBookId(), ipAddress);
                    }
                } else {
                    book.setBookId(existingBook.getBookId());
                    success = bookDAO.updateBook(book);
                    if (success) {
                        String ipAddress;
                        try {
                            ipAddress = InetAddress.getLocalHost().getHostAddress();
                        } catch (UnknownHostException e) {
                            ipAddress = "unknown";
                        }
                        auditLogDAO.logAction(currentUser.getUserId(), "UPDATE_BOOK",
                                "Updated book: " + book.getTitle(), "Book", book.getBookId(), ipAddress);
                    }
                }

                if (success) {
                    loadBooks();
                    showAlert(Alert.AlertType.INFORMATION, "Success",
                            existingBook == null ? "Book added successfully." : "Book updated successfully.");
                }
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Error", "Database error: " + e.getMessage());
            }
        });
    }

    @FXML
    private void handleRefresh() {
        loadBooks();
        searchField.clear();
    }
}