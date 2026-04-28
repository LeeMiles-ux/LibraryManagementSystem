package com.library.dao;

import com.library.database.DatabaseConnection;
import com.library.models.Book;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BookDAO {
    private static final Logger logger = LogManager.getLogger(BookDAO.class);

    // CREATE - Add new book
    public boolean addBook(Book book) throws SQLException {
        String sql = "INSERT INTO books (isbn, title, author, publisher, publication_year, genre, " +
                "total_copies, available_copies, location, image_path, description, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, book.getIsbn());
            pstmt.setString(2, book.getTitle());
            pstmt.setString(3, book.getAuthor());
            pstmt.setString(4, book.getPublisher());
            pstmt.setInt(5, book.getPublicationYear());
            pstmt.setString(6, book.getGenre());
            pstmt.setInt(7, book.getTotalCopies());
            pstmt.setInt(8, book.getAvailableCopies());
            pstmt.setString(9, book.getLocation());
            pstmt.setString(10, book.getImagePath());
            pstmt.setString(11, book.getDescription());
            pstmt.setString(12, book.getStatus());

            int affected = pstmt.executeUpdate();
            if (affected > 0) {
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        book.setBookId(rs.getInt(1));
                    }
                }
                logger.info("Book added: " + book.getTitle());
                return true;
            }
            return false;
        } catch (SQLException e) {
            logger.error("Error adding book: " + e.getMessage());
            throw e;
        }
    }

    // READ - Get book by ID
    public Book getBookById(int bookId) throws SQLException {
        String sql = "SELECT * FROM books WHERE book_id = ?";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setInt(1, bookId);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return extractBookFromResultSet(rs);
            }
            return null;
        }
    }

    // READ - Get book by ISBN
    public Book getBookByIsbn(String isbn) throws SQLException {
        String sql = "SELECT * FROM books WHERE isbn = ?";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setString(1, isbn);
            ResultSet rs = pstmt.executeQuery();

            if (rs.next()) {
                return extractBookFromResultSet(rs);
            }
            return null;
        }
    }

    // READ - Get all books
    public List<Book> getAllBooks() throws SQLException {
        List<Book> books = new ArrayList<>();
        String sql = "SELECT * FROM books ORDER BY title";

        try (Statement stmt = DatabaseConnection.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                books.add(extractBookFromResultSet(rs));
            }
        }
        return books;
    }

    // READ - Search books by various criteria
    public List<Book> searchBooks(String keyword) throws SQLException {
        List<Book> books = new ArrayList<>();
        String sql = "SELECT * FROM books WHERE title LIKE ? OR author LIKE ? OR isbn LIKE ? " +
                "ORDER BY title";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            String searchPattern = "%" + keyword + "%";
            pstmt.setString(1, searchPattern);
            pstmt.setString(2, searchPattern);
            pstmt.setString(3, searchPattern);

            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                books.add(extractBookFromResultSet(rs));
            }
        }
        return books;
    }

    // READ - Get available books (copies > 0)
    public List<Book> getAvailableBooks() throws SQLException {
        List<Book> books = new ArrayList<>();
        String sql = "SELECT * FROM books WHERE available_copies > 0 AND status = 'AVAILABLE' ORDER BY title";

        try (Statement stmt = DatabaseConnection.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                books.add(extractBookFromResultSet(rs));
            }
        }
        return books;
    }

    // READ - Get books by genre
    public List<Book> getBooksByGenre(String genre) throws SQLException {
        List<Book> books = new ArrayList<>();
        String sql = "SELECT * FROM books WHERE genre = ? ORDER BY title";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setString(1, genre);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                books.add(extractBookFromResultSet(rs));
            }
        }
        return books;
    }

    // UPDATE - Update book details
    public boolean updateBook(Book book) throws SQLException {
        String sql = "UPDATE books SET isbn = ?, title = ?, author = ?, publisher = ?, publication_year = ?, " +
                "genre = ?, total_copies = ?, available_copies = ?, location = ?, image_path = ?, " +
                "description = ?, status = ? WHERE book_id = ?";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setString(1, book.getIsbn());
            pstmt.setString(2, book.getTitle());
            pstmt.setString(3, book.getAuthor());
            pstmt.setString(4, book.getPublisher());
            pstmt.setInt(5, book.getPublicationYear());
            pstmt.setString(6, book.getGenre());
            pstmt.setInt(7, book.getTotalCopies());
            pstmt.setInt(8, book.getAvailableCopies());
            pstmt.setString(9, book.getLocation());
            pstmt.setString(10, book.getImagePath());
            pstmt.setString(11, book.getDescription());
            pstmt.setString(12, book.getStatus());
            pstmt.setInt(13, book.getBookId());

            int affected = pstmt.executeUpdate();
            logger.info("Book updated: " + book.getTitle());
            return affected > 0;
        }
    }

    // DELETE - Remove book (only if no active borrowings)
    public boolean deleteBook(int bookId) throws SQLException {
        // Check for active borrowings first
        String checkSql = "SELECT COUNT(*) FROM borrowing_records WHERE book_id = ? AND status IN ('BORROWED', 'OVERDUE')";
        try (PreparedStatement checkStmt = DatabaseConnection.prepareStatement(checkSql)) {
            checkStmt.setInt(1, bookId);
            ResultSet rs = checkStmt.executeQuery();
            if (rs.next() && rs.getInt(1) > 0) {
                logger.warn("Cannot delete book with active borrowings: " + bookId);
                return false;
            }
        }

        String sql = "DELETE FROM books WHERE book_id = ?";
        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setInt(1, bookId);
            int affected = pstmt.executeUpdate();
            logger.info("Book deleted: " + bookId);
            return affected > 0;
        }
    }

    // Helper: Extract book from ResultSet
    private Book extractBookFromResultSet(ResultSet rs) throws SQLException {
        Book book = new Book();
        book.setBookId(rs.getInt("book_id"));
        book.setIsbn(rs.getString("isbn"));
        book.setTitle(rs.getString("title"));
        book.setAuthor(rs.getString("author"));
        book.setPublisher(rs.getString("publisher"));
        book.setPublicationYear(rs.getInt("publication_year"));
        book.setGenre(rs.getString("genre"));
        book.setTotalCopies(rs.getInt("total_copies"));
        book.setAvailableCopies(rs.getInt("available_copies"));
        book.setLocation(rs.getString("location"));
        book.setImagePath(rs.getString("image_path"));
        book.setDescription(rs.getString("description"));
        book.setAddedDate(rs.getDate("added_date"));
        book.setStatus(rs.getString("status"));
        return book;
    }
}