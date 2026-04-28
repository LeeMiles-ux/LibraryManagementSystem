package com.library.models;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;

public class BorrowingRecord {
    private int borrowId;
    private int userId;
    private String userName;      // For display purposes
    private int bookId;
    private String bookTitle;     // For display purposes
    private Date borrowDate;
    private Date dueDate;
    private Date returnDate;
    private String status;        // BORROWED, RETURNED, OVERDUE, LOST
    private BigDecimal fineAmount;
    private boolean finePaid;
    private String notes;
    private int processedBy;
    private String processedByName;  // For display
    private Timestamp createdAt;

    // Calculated field
    private boolean isOverdue() {
        Date today = new Date(System.currentTimeMillis());
        return "BORROWED".equals(status) && dueDate.before(today);
    }

    // Getters and Setters (abbreviated for space - implement all)
    public int getBorrowId() { return borrowId; }
    public void setBorrowId(int borrowId) { this.borrowId = borrowId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public int getBookId() { return bookId; }
    public void setBookId(int bookId) { this.bookId = bookId; }

    public String getBookTitle() { return bookTitle; }
    public void setBookTitle(String bookTitle) { this.bookTitle = bookTitle; }

    public Date getBorrowDate() { return borrowDate; }
    public void setBorrowDate(Date borrowDate) { this.borrowDate = borrowDate; }

    public Date getDueDate() { return dueDate; }
    public void setDueDate(Date dueDate) { this.dueDate = dueDate; }

    public Date getReturnDate() { return returnDate; }
    public void setReturnDate(Date returnDate) { this.returnDate = returnDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public BigDecimal getFineAmount() { return fineAmount; }
    public void setFineAmount(BigDecimal fineAmount) { this.fineAmount = fineAmount; }

    public boolean isFinePaid() { return finePaid; }
    public void setFinePaid(boolean finePaid) { this.finePaid = finePaid; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public int getProcessedBy() { return processedBy; }
    public void setProcessedBy(int processedBy) { this.processedBy = processedBy; }

    public String getProcessedByName() { return processedByName; }
    public void setProcessedByName(String processedByName) { this.processedByName = processedByName; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}