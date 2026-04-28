package com.library.dao;

import com.library.database.DatabaseConnection;
import com.library.models.BorrowingRecord;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class BorrowingDAO {
    private static final Logger logger = LogManager.getLogger(BorrowingDAO.class);
    private final BookDAO bookDAO = new BookDAO();

    // MAIN TRANSACTION - Borrow a book (with transaction handling)
    public boolean borrowBook(int userId, int bookId, int processedBy, int loanDurationDays) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);  // Start transaction

            // 1. Check if book is available
            String checkSql = "SELECT available_copies FROM books WHERE book_id = ? FOR UPDATE";
            pstmt = conn.prepareStatement(checkSql);
            pstmt.setInt(1, bookId);
            rs = pstmt.executeQuery();

            if (!rs.next() || rs.getInt("available_copies") <= 0) {
                conn.rollback();
                logger.warn("Book not available for borrowing: " + bookId);
                return false;
            }

            // 2. Check if user has reached maximum borrow limit (e.g., 5 books)
            String userBorrowCountSql = "SELECT COUNT(*) FROM borrowing_records WHERE user_id = ? AND status = 'BORROWED'";
            pstmt = conn.prepareStatement(userBorrowCountSql);
            pstmt.setInt(1, userId);
            rs = pstmt.executeQuery();
            if (rs.next() && rs.getInt(1) >= 5) {
                conn.rollback();
                logger.warn("User reached maximum borrow limit: " + userId);
                return false;
            }

            // 3. Calculate due date
            LocalDate dueDate = LocalDate.now().plusDays(loanDurationDays);

            // 4. Create borrowing record
            String insertSql = "INSERT INTO borrowing_records (user_id, book_id, borrow_date, due_date, status, processed_by) " +
                    "VALUES (?, ?, CURDATE(), ?, 'BORROWED', ?)";
            pstmt = conn.prepareStatement(insertSql);
            pstmt.setInt(1, userId);
            pstmt.setInt(2, bookId);
            pstmt.setDate(3, Date.valueOf(dueDate));
            pstmt.setInt(4, processedBy);
            pstmt.executeUpdate();

            // 5. Decrement available copies
            String updateSql = "UPDATE books SET available_copies = available_copies - 1 WHERE book_id = ?";
            pstmt = conn.prepareStatement(updateSql);
            pstmt.setInt(1, bookId);
            pstmt.executeUpdate();

            conn.commit();  // Commit transaction
            logger.info("Book borrowed: User " + userId + ", Book " + bookId);
            return true;

        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ex) {
                    logger.error("Rollback failed: " + ex.getMessage());
                }
            }
            logger.error("Error borrowing book: " + e.getMessage());
            throw e;
        } finally {
            if (pstmt != null) try { pstmt.close(); } catch (SQLException e) {}
            if (rs != null) try { rs.close(); } catch (SQLException e) {}
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                } catch (SQLException e) {
                    logger.error("Error resetting auto-commit: " + e.getMessage());
                }
            }
        }
    }

    // MAIN TRANSACTION - Return a book (calculate fines)
    public BigDecimal returnBook(int borrowId, int processedBy) throws SQLException {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        BigDecimal fineAmount = BigDecimal.ZERO;

        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            // 1. Get borrowing record
            String selectSql = "SELECT * FROM borrowing_records WHERE borrow_id = ? FOR UPDATE";
            pstmt = conn.prepareStatement(selectSql);
            pstmt.setInt(1, borrowId);
            rs = pstmt.executeQuery();

            if (!rs.next()) {
                conn.rollback();
                logger.warn("Borrowing record not found: " + borrowId);
                return fineAmount;
            }

            int bookId = rs.getInt("book_id");
            Date dueDate = rs.getDate("due_date");
            String currentStatus = rs.getString("status");

            if ("RETURNED".equals(currentStatus)) {
                conn.rollback();
                logger.warn("Book already returned: " + borrowId);
                return fineAmount;
            }

            // 2. Calculate fine if overdue
            LocalDate today = LocalDate.now();
            LocalDate due = dueDate.toLocalDate();

            if (today.isAfter(due)) {
                long daysOverdue = ChronoUnit.DAYS.between(due, today);
                // Get fine per day from settings
                String fineSettingsSql = "SELECT fine_per_day FROM fine_settings LIMIT 1";
                PreparedStatement fineStmt = conn.prepareStatement(fineSettingsSql);
                ResultSet fineRs = fineStmt.executeQuery();
                BigDecimal finePerDay = fineRs.next() ? fineRs.getBigDecimal("fine_per_day") : BigDecimal.valueOf(5);
                fineStmt.close();
                fineRs.close();

                fineAmount = finePerDay.multiply(BigDecimal.valueOf(daysOverdue));
            }

            // 3. Update borrowing record
            String updateSql = "UPDATE borrowing_records SET return_date = CURDATE(), status = 'RETURNED', " +
                    "fine_amount = ?, processed_by = ? WHERE borrow_id = ?";
            pstmt = conn.prepareStatement(updateSql);
            pstmt.setBigDecimal(1, fineAmount);
            pstmt.setInt(2, processedBy);
            pstmt.setInt(3, borrowId);
            pstmt.executeUpdate();

            // 4. Increment available copies
            String bookUpdateSql = "UPDATE books SET available_copies = available_copies + 1 WHERE book_id = ?";
            pstmt = conn.prepareStatement(bookUpdateSql);
            pstmt.setInt(1, bookId);
            pstmt.executeUpdate();

            conn.commit();
            logger.info("Book returned: Borrow ID " + borrowId + ", Fine: " + fineAmount);
            return fineAmount;

        } catch (SQLException e) {
            if (conn != null) {
                try { conn.rollback(); } catch (SQLException ex) {}
            }
            logger.error("Error returning book: " + e.getMessage());
            throw e;
        } finally {
            if (pstmt != null) try { pstmt.close(); } catch (SQLException e) {}
            if (rs != null) try { rs.close(); } catch (SQLException e) {}
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException e) {}
            }
        }
    }

    // READ - Get all borrowing records
    public List<BorrowingRecord> getAllBorrowingRecords() throws SQLException {
        List<BorrowingRecord> records = new ArrayList<>();
        String sql = "SELECT b.*, u.username as user_name, bk.title as book_title, " +
                "p.username as processed_by_name " +
                "FROM borrowing_records b " +
                "JOIN users u ON b.user_id = u.user_id " +
                "JOIN books bk ON b.book_id = bk.book_id " +
                "LEFT JOIN users p ON b.processed_by = p.user_id " +
                "ORDER BY b.borrow_date DESC";

        try (Statement stmt = DatabaseConnection.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                records.add(extractBorrowingFromResultSet(rs));
            }
        }
        return records;
    }

    // READ - Get active borrowings (not returned)
    public List<BorrowingRecord> getActiveBorrowings() throws SQLException {
        List<BorrowingRecord> records = new ArrayList<>();
        String sql = "SELECT b.*, u.username as user_name, bk.title as book_title, " +
                "p.username as processed_by_name " +
                "FROM borrowing_records b " +
                "JOIN users u ON b.user_id = u.user_id " +
                "JOIN books bk ON b.book_id = bk.book_id " +
                "LEFT JOIN users p ON b.processed_by = p.user_id " +
                "WHERE b.status IN ('BORROWED', 'OVERDUE') " +
                "ORDER BY b.due_date ASC";

        try (Statement stmt = DatabaseConnection.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                records.add(extractBorrowingFromResultSet(rs));
            }
        }
        return records;
    }

    // READ - Get borrowings by user
    public List<BorrowingRecord> getBorrowingsByUser(int userId) throws SQLException {
        List<BorrowingRecord> records = new ArrayList<>();
        String sql = "SELECT b.*, u.username as user_name, bk.title as book_title, " +
                "p.username as processed_by_name " +
                "FROM borrowing_records b " +
                "JOIN users u ON b.user_id = u.user_id " +
                "JOIN books bk ON b.book_id = bk.book_id " +
                "LEFT JOIN users p ON b.processed_by = p.user_id " +
                "WHERE b.user_id = ? " +
                "ORDER BY b.borrow_date DESC";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                records.add(extractBorrowingFromResultSet(rs));
            }
        }
        return records;
    }

    // READ - Get overdue borrowings
    public List<BorrowingRecord> getOverdueBorrowings() throws SQLException {
        List<BorrowingRecord> records = new ArrayList<>();
        String sql = "SELECT b.*, u.username as user_name, bk.title as book_title, " +
                "p.username as processed_by_name " +
                "FROM borrowing_records b " +
                "JOIN users u ON b.user_id = u.user_id " +
                "JOIN books bk ON b.book_id = bk.book_id " +
                "LEFT JOIN users p ON b.processed_by = p.user_id " +
                "WHERE b.status IN ('BORROWED', 'OVERDUE') AND b.due_date < CURDATE() " +
                "ORDER BY b.due_date ASC";

        try (Statement stmt = DatabaseConnection.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                records.add(extractBorrowingFromResultSet(rs));
            }
        }
        return records;
    }

    private BorrowingRecord extractBorrowingFromResultSet(ResultSet rs) throws SQLException {
        BorrowingRecord record = new BorrowingRecord();
        record.setBorrowId(rs.getInt("borrow_id"));
        record.setUserId(rs.getInt("user_id"));
        record.setUserName(rs.getString("user_name"));
        record.setBookId(rs.getInt("book_id"));
        record.setBookTitle(rs.getString("book_title"));
        record.setBorrowDate(rs.getDate("borrow_date"));
        record.setDueDate(rs.getDate("due_date"));
        record.setReturnDate(rs.getDate("return_date"));
        record.setStatus(rs.getString("status"));
        record.setFineAmount(rs.getBigDecimal("fine_amount"));
        record.setFinePaid(rs.getBoolean("fine_paid"));
        record.setNotes(rs.getString("notes"));
        record.setProcessedBy(rs.getInt("processed_by"));
        record.setProcessedByName(rs.getString("processed_by_name"));
        record.setCreatedAt(rs.getTimestamp("created_at"));
        return record;
    }
}