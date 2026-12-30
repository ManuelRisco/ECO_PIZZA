package com.ecopizza.identity.domain.model;

import java.time.LocalDateTime;

public class AuditLog {

    private Long id;
    private Integer userId;
    private ActionType actionType;
    private String entityType;
    private Integer entityId;
    private String ipAddress;
    private String userAgent;
    private String requestMethod;
    private String requestUrl;
    private String oldValues;
    private String newValues;
    private String description;
    private Status status = Status.SUCCESS;
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum ActionType {
        LOGIN,
        LOGOUT,
        CREATE,
        UPDATE,
        DELETE,
        VIEW,
        EXPORT,
        FAILED_LOGIN
    }

    public enum Status {
        SUCCESS,
        FAILED,
        WARNING
    }

    public AuditLog() {
    }

    public AuditLog(Integer userId, ActionType actionType, String description) {
        this.userId = userId;
        this.actionType = actionType;
        this.description = description;
        this.status = Status.SUCCESS;
        this.createdAt = LocalDateTime.now();
    }

    public AuditLog(Long id, Integer userId, ActionType actionType, String entityType, Integer entityId,
                    String ipAddress, String userAgent, String requestMethod, String requestUrl,
                    String oldValues, String newValues, String description, Status status, LocalDateTime createdAt) {
        this.id = id;
        this.userId = userId;
        this.actionType = actionType;
        this.entityType = entityType;
        this.entityId = entityId;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.requestMethod = requestMethod;
        this.requestUrl = requestUrl;
        this.oldValues = oldValues;
        this.newValues = newValues;
        this.description = description;
        this.status = status != null ? status : Status.SUCCESS;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public static String normalizeIp(String ip) {
        if (ip == null) {
            return null;
        }
        int commaIdx = ip.indexOf(',');
        String clean = (commaIdx > 0 ? ip.substring(0, commaIdx) : ip).trim();
        return clean.length() > 45 ? clean.substring(0, 45) : clean;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private Long id;
        private Integer userId;
        private ActionType actionType;
        private String entityType;
        private Integer entityId;
        private String ipAddress;
        private String userAgent;
        private String requestMethod;
        private String requestUrl;
        private String oldValues;
        private String newValues;
        private String description;
        private Status status = Status.SUCCESS;
        private LocalDateTime createdAt = LocalDateTime.now();

        private Builder() {
        }

        public Builder id(Long id) { this.id = id; return this; }
        public Builder userId(Integer userId) { this.userId = userId; return this; }
        public Builder actionType(ActionType actionType) { this.actionType = actionType; return this; }
        public Builder entityType(String entityType) { this.entityType = entityType; return this; }
        public Builder entityId(Integer entityId) { this.entityId = entityId; return this; }
        public Builder ipAddress(String ipAddress) { this.ipAddress = ipAddress; return this; }
        public Builder userAgent(String userAgent) { this.userAgent = userAgent; return this; }
        public Builder requestMethod(String requestMethod) { this.requestMethod = requestMethod; return this; }
        public Builder requestUrl(String requestUrl) { this.requestUrl = requestUrl; return this; }
        public Builder oldValues(String oldValues) { this.oldValues = oldValues; return this; }
        public Builder newValues(String newValues) { this.newValues = newValues; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder status(Status status) { this.status = status; return this; }
        public Builder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public AuditLog build() {
            return new AuditLog(id, userId, actionType, entityType, entityId, ipAddress, userAgent,
                    requestMethod, requestUrl, oldValues, newValues, description, status, createdAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Integer getUserId() { return userId; }
    public void setUserId(Integer userId) { this.userId = userId; }
    public ActionType getActionType() { return actionType; }
    public void setActionType(ActionType actionType) { this.actionType = actionType; }
    public String getEntityType() { return entityType; }
    public void setEntityType(String entityType) { this.entityType = entityType; }
    public Integer getEntityId() { return entityId; }
    public void setEntityId(Integer entityId) { this.entityId = entityId; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
    public String getRequestMethod() { return requestMethod; }
    public void setRequestMethod(String requestMethod) { this.requestMethod = requestMethod; }
    public String getRequestUrl() { return requestUrl; }
    public void setRequestUrl(String requestUrl) { this.requestUrl = requestUrl; }
    public String getOldValues() { return oldValues; }
    public void setOldValues(String oldValues) { this.oldValues = oldValues; }
    public String getNewValues() { return newValues; }
    public void setNewValues(String newValues) { this.newValues = newValues; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
