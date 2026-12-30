package com.ecopizza.identity.application.dto;

import com.ecopizza.identity.domain.model.AuditLog;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class AuditLogDTO {

    private Long id;
    private Integer userId;
    private String userName;
    private String actionType;
    private String entityType;
    private Integer entityId;
    private String ipAddress;
    private String userAgent;
    private String requestMethod;
    private String requestUrl;
    private String oldValues;
    private String newValues;
    private String description;
    private String status;
    private LocalDateTime createdAt;

    public AuditLogDTO(AuditLog auditLog) {
        this.id = auditLog.getId();
        this.userId = auditLog.getUserId();
        this.actionType = auditLog.getActionType() != null ? auditLog.getActionType().name() : null;
        this.entityType = auditLog.getEntityType();
        this.entityId = auditLog.getEntityId();
        this.ipAddress = auditLog.getIpAddress();
        this.userAgent = auditLog.getUserAgent();
        this.requestMethod = auditLog.getRequestMethod();
        this.requestUrl = auditLog.getRequestUrl();
        this.oldValues = auditLog.getOldValues();
        this.newValues = auditLog.getNewValues();
        this.description = auditLog.getDescription();
        this.status = auditLog.getStatus() != null ? auditLog.getStatus().name() : null;
        this.createdAt = auditLog.getCreatedAt();
    }
}
