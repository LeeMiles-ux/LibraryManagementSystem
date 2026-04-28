package com.library.controller;

import com.library.dao.AuditLogDAO;
import com.library.models.AuditLog;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;

import java.sql.SQLException;

public class AuditLogsController extends BaseController {

    @FXML private TableView<AuditLog> logsTable;
    @FXML private TableColumn<AuditLog, Integer> colLogId;
    @FXML private TableColumn<AuditLog, String> colUserName;
    @FXML private TableColumn<AuditLog, String> colActionType;
    @FXML private TableColumn<AuditLog, String> colDescription;
    @FXML private TableColumn<AuditLog, String> colAffectedEntity;
    @FXML private TableColumn<AuditLog, String> colTimestamp;

    private final AuditLogDAO auditLogDAO = new AuditLogDAO();
    private ObservableList<AuditLog> logList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupTableColumns();
        loadLogs();
    }

    private void setupTableColumns() {
        colLogId.setCellValueFactory(new PropertyValueFactory<>("logId"));
        colUserName.setCellValueFactory(new PropertyValueFactory<>("userName"));
        colActionType.setCellValueFactory(new PropertyValueFactory<>("actionType"));
        colDescription.setCellValueFactory(new PropertyValueFactory<>("actionDescription"));
        colAffectedEntity.setCellValueFactory(new PropertyValueFactory<>("affectedEntity"));
        colTimestamp.setCellValueFactory(cellData -> new SimpleStringProperty(cellData.getValue().getTimestamp().toString()));
    }

    private void loadLogs() {
        try {
            logList.setAll(auditLogDAO.getAllLogs());
            logsTable.setItems(logList);
        } catch (SQLException e) {
            showAlert(javafx.scene.control.Alert.AlertType.ERROR, "Error", "Failed to load logs: " + e.getMessage());
        }
    }

    @FXML
    private void handleRefresh() {
        loadLogs();
    }
}