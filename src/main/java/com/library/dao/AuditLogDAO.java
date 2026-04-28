package com.library.dao;

import com.library.database.DatabaseConnection;
import com.library.models.AuditLog;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AuditLogDAO {
    private static final Logger logger = LogManager.getLogger(AuditLogDAO.class);

    // CREATE - Log an action
    public void logAction(int userId, String actionType, String actionDescription,
                          String affectedEntity, int affectedId, String ipAddress) throws SQLException {
        String sql = "INSERT INTO audit_logs (user_id, action_type, action_description, " +
                "affected_entity, affected_id, ip_address) VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            pstmt.setString(2, actionType);
            pstmt.setString(3, actionDescription);
            pstmt.setString(4, affectedEntity);
            pstmt.setInt(5, affectedId);
            pstmt.setString(6, ipAddress);
            pstmt.executeUpdate();
            logger.info("Audit log created: " + actionType + " by user " + userId);
        }
    }

    // READ - Get all audit logs
    public List<AuditLog> getAllLogs() throws SQLException {
        List<AuditLog> logs = new ArrayList<>();
        String sql = "SELECT l.*, u.username as user_name FROM audit_logs l " +
                "JOIN users u ON l.user_id = u.user_id ORDER BY l.timestamp DESC";

        try (Statement stmt = DatabaseConnection.getConnection().createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                logs.add(extractLogFromResultSet(rs));
            }
        }
        return logs;
    }

    // READ - Get logs by user
    public List<AuditLog> getLogsByUser(int userId) throws SQLException {
        List<AuditLog> logs = new ArrayList<>();
        String sql = "SELECT l.*, u.username as user_name FROM audit_logs l " +
                "JOIN users u ON l.user_id = u.user_id WHERE l.user_id = ? " +
                "ORDER BY l.timestamp DESC";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setInt(1, userId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                logs.add(extractLogFromResultSet(rs));
            }
        }
        return logs;
    }

    // READ - Get logs by action type
    public List<AuditLog> getLogsByActionType(String actionType) throws SQLException {
        List<AuditLog> logs = new ArrayList<>();
        String sql = "SELECT l.*, u.username as user_name FROM audit_logs l " +
                "JOIN users u ON l.user_id = u.user_id WHERE l.action_type = ? " +
                "ORDER BY l.timestamp DESC";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setString(1, actionType);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                logs.add(extractLogFromResultSet(rs));
            }
        }
        return logs;
    }

    // READ - Get logs by date range
    public List<AuditLog> getLogsByDateRange(Timestamp start, Timestamp end) throws SQLException {
        List<AuditLog> logs = new ArrayList<>();
        String sql = "SELECT l.*, u.username as user_name FROM audit_logs l " +
                "JOIN users u ON l.user_id = u.user_id " +
                "WHERE l.timestamp BETWEEN ? AND ? ORDER BY l.timestamp DESC";

        try (PreparedStatement pstmt = DatabaseConnection.prepareStatement(sql)) {
            pstmt.setTimestamp(1, start);
            pstmt.setTimestamp(2, end);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                logs.add(extractLogFromResultSet(rs));
            }
        }
        return logs;
    }

    private AuditLog extractLogFromResultSet(ResultSet rs) throws SQLException {
        AuditLog log = new AuditLog();
        log.setLogId(rs.getInt("log_id"));
        log.setUserId(rs.getInt("user_id"));
        log.setUserName(rs.getString("user_name"));
        log.setActionType(rs.getString("action_type"));
        log.setActionDescription(rs.getString("action_description"));
        log.setAffectedEntity(rs.getString("affected_entity"));
        log.setAffectedId(rs.getInt("affected_id"));
        log.setIpAddress(rs.getString("ip_address"));
        log.setTimestamp(rs.getTimestamp("timestamp"));
        return log;
    }
}