package com.ecopizza.identity.infrastructure.out.persistence.adapter;

import com.ecopizza.identity.domain.model.AuditLog;
import com.ecopizza.identity.domain.port.out.AuditLogRepositoryPort;
import com.ecopizza.identity.infrastructure.out.persistence.mapper.AuditLogPersistenceMapper;
import com.ecopizza.identity.infrastructure.out.persistence.repository.AuditLogJpaRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class AuditLogPersistenceAdapter implements AuditLogRepositoryPort {

    private final AuditLogJpaRepository jpaRepository;
    private final AuditLogPersistenceMapper mapper;

    public AuditLogPersistenceAdapter(AuditLogJpaRepository jpaRepository, AuditLogPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public AuditLog save(AuditLog auditLog) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(auditLog)));
    }

    @Override
    public Optional<AuditLog> findById(Long id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<AuditLog> findTop100ByOrderByCreatedAtDesc() {
        return jpaRepository.findTop100ByOrderByCreatedAtDesc().stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<AuditLog> findRecentLogs(LocalDateTime since) {
        return jpaRepository.findRecentLogs(since).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<AuditLog> findByUserId(Integer userId) {
        return jpaRepository.findByUserId(userId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<AuditLog> findByUserIdAndCreatedAtBetween(Integer userId, LocalDateTime start, LocalDateTime end) {
        return jpaRepository.findByUserIdAndCreatedAtBetween(userId, start, end).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<AuditLog> findByActionType(AuditLog.ActionType actionType) {
        return jpaRepository.findByActionType(actionType).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<AuditLog> findByActionTypeAndUserId(AuditLog.ActionType actionType, Integer userId) {
        return jpaRepository.findByActionTypeAndUserId(actionType, userId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<AuditLog> findByEntityTypeAndEntityId(String entityType, Integer entityId) {
        return jpaRepository.findByEntityTypeAndEntityId(entityType, entityId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<AuditLog> findByStatus(AuditLog.Status status) {
        return jpaRepository.findByStatus(status).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<AuditLog> findByActionTypeAndStatusOrderByCreatedAtDesc(AuditLog.ActionType actionType, AuditLog.Status status) {
        return jpaRepository.findByActionTypeAndStatusOrderByCreatedAtDesc(actionType, status).stream()
                .map(mapper::toDomain).toList();
    }

    @Override
    public Long countFailedLoginAttempts(Integer userId, LocalDateTime since) {
        return jpaRepository.countFailedLoginAttempts(userId, since);
    }

    @Override
    public List<AuditLog> findByIpAddressAndCreatedAtBetween(String ipAddress, LocalDateTime start, LocalDateTime end) {
        return jpaRepository.findByIpAddressAndCreatedAtBetween(ipAddress, start, end).stream()
                .map(mapper::toDomain).toList();
    }
}
