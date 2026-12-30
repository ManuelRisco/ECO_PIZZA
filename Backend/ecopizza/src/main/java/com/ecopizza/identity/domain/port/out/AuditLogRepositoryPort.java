package com.ecopizza.identity.domain.port.out;

import com.ecopizza.identity.domain.model.AuditLog;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AuditLogRepositoryPort {

    AuditLog save(AuditLog auditLog);

    Optional<AuditLog> findById(Long id);

    List<AuditLog> findTop100ByOrderByCreatedAtDesc();

    List<AuditLog> findRecentLogs(LocalDateTime since);

    List<AuditLog> findByUserId(Integer userId);

    List<AuditLog> findByUserIdAndCreatedAtBetween(Integer userId, LocalDateTime start, LocalDateTime end);

    List<AuditLog> findByActionType(AuditLog.ActionType actionType);

    List<AuditLog> findByActionTypeAndUserId(AuditLog.ActionType actionType, Integer userId);

    List<AuditLog> findByEntityTypeAndEntityId(String entityType, Integer entityId);

    List<AuditLog> findByStatus(AuditLog.Status status);

    List<AuditLog> findByActionTypeAndStatusOrderByCreatedAtDesc(AuditLog.ActionType actionType, AuditLog.Status status);

    Long countFailedLoginAttempts(Integer userId, LocalDateTime since);

    List<AuditLog> findByIpAddressAndCreatedAtBetween(String ipAddress, LocalDateTime start, LocalDateTime end);
}
