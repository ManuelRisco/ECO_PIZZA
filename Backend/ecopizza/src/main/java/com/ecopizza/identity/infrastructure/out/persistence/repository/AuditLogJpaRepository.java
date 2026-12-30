package com.ecopizza.identity.infrastructure.out.persistence.repository;

import com.ecopizza.identity.domain.model.AuditLog;
import com.ecopizza.identity.infrastructure.out.persistence.entity.AuditLogJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AuditLogJpaRepository extends JpaRepository<AuditLogJpaEntity, Long> {

    List<AuditLogJpaEntity> findByUserId(Integer userId);

    List<AuditLogJpaEntity> findByUserIdAndCreatedAtBetween(Integer userId, LocalDateTime start, LocalDateTime end);

    List<AuditLogJpaEntity> findByActionType(AuditLog.ActionType actionType);

    List<AuditLogJpaEntity> findByActionTypeAndUserId(AuditLog.ActionType actionType, Integer userId);

    List<AuditLogJpaEntity> findByEntityTypeAndEntityId(String entityType, Integer entityId);

    List<AuditLogJpaEntity> findByStatus(AuditLog.Status status);

    List<AuditLogJpaEntity> findByActionTypeAndStatusOrderByCreatedAtDesc(
            AuditLog.ActionType actionType, AuditLog.Status status);

    @Query("SELECT a FROM AuditLogJpaEntity a WHERE a.createdAt >= :since ORDER BY a.createdAt DESC")
    List<AuditLogJpaEntity> findRecentLogs(@Param("since") LocalDateTime since);

    List<AuditLogJpaEntity> findByIpAddressAndCreatedAtBetween(String ipAddress, LocalDateTime start, LocalDateTime end);

    @Query("SELECT COUNT(a) FROM AuditLogJpaEntity a WHERE a.userId = :userId " +
            "AND a.actionType = 'FAILED_LOGIN' " +
            "AND a.createdAt >= :since")
    Long countFailedLoginAttempts(@Param("userId") Integer userId, @Param("since") LocalDateTime since);

    List<AuditLogJpaEntity> findTop100ByOrderByCreatedAtDesc();
}
