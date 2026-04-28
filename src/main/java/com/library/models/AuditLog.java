package com.library.models;

import java.sql.Timestamp;

public class AuditLog {
    private int logId;
    private int userId;
    private String userName;  // For display
    private String actionType;
    private String actionDescription;
    private String affectedEntity;
    private int affectedId;
    private String ipAddress;
    private Timestamp timestamp;

    // Getters and Setters (implement all)
    public int getLogId() { return logId; }
    public void setLogId(int logId) { this.logId = logId; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }

    public String getActionDescription() { return actionDescription; }
    public void setActionDescription(String actionDescription) { this.actionDescription = actionDescription; }

    public String getAffectedEntity() { return affectedEntity; }
    public void setAffectedEntity(String affectedEntity) { this.affectedEntity = affectedEntity; }

    public int getAffectedId() { return affectedId; }
    public void setAffectedId(int affectedId) { this.affectedId = affectedId; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }
}