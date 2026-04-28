package com.library.controller;

import com.library.utils.ReportGenerator;
import javafx.fxml.FXML;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Alert;

import java.sql.Date;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

public class ReportsController extends BaseController {

    @FXML private DatePicker fromDatePicker;
    @FXML private DatePicker toDatePicker;

    @FXML
    public void initialize() {
        fromDatePicker.setValue(LocalDate.now().minusMonths(1));
        toDatePicker.setValue(LocalDate.now());
    }

    @FXML
    private void generateBookReport() {
        Map<String, Object> params = new HashMap<>();
        params.put("companyName", "Library Management System");
        params.put("generatedBy", currentUser.getFullName());
        ReportGenerator.generateReport("BookInventoryReport", params);
    }

    @FXML
    private void generateBorrowingReport() {
        Map<String, Object> params = new HashMap<>();
        params.put("companyName", "Library Management System");
        params.put("generatedBy", currentUser.getFullName());

        // Add date filters
        if (fromDatePicker.getValue() != null) {
            params.put("fromDate", Date.valueOf(fromDatePicker.getValue()));
        }
        if (toDatePicker.getValue() != null) {
            params.put("toDate", Date.valueOf(toDatePicker.getValue()));
        }

        ReportGenerator.generateReport("BorrowingHistoryReport", params);
    }

    @FXML
    private void generateOverdueReport() {
        Map<String, Object> params = new HashMap<>();
        params.put("companyName", "Library Management System");
        params.put("generatedBy", currentUser.getFullName());
        ReportGenerator.generateReport("OverdueBooksReport", params);
    }

    @FXML
    private void generateUserReport() {
        Map<String, Object> params = new HashMap<>();
        params.put("companyName", "Library Management System");
        params.put("generatedBy", currentUser.getFullName());
        ReportGenerator.generateReport("UserActivityReport", params);
    }

    @FXML
    private void applyFilter() {
        // Just refresh borrowing report with new filter values
        generateBorrowingReport();
    }
}