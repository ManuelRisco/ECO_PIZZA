package com.ecopizza.identity.infrastructure.out.persistence.mapper;

import com.ecopizza.identity.domain.model.AuditLog;
import com.ecopizza.identity.infrastructure.out.persistence.entity.AuditLogJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class AuditLogPersistenceMapper {

    public AuditLog toDomain(AuditLogJpaEntity entity) {
        if (entity == null) {
            return null;
        }
        return new AuditLog(
                entity.getId(),
                entity.getUserId(),
                entity.getActionType(),
                entity.getEntityType(),
                entity.getEntityId(),
                entity.getIpAddress(),
                entity.getUserAgent(),
                entity.getRequestMethod(),
                entity.getRequestUrl(),
                entity.getOldValues(),
                entity.getNewValues(),
                entity.getDescription(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }

    public AuditLogJpaEntity toEntity(AuditLog domain) {
        if (domain == null) {
            return null;
        }
        AuditLogJpaEntity entity = new AuditLogJpaEntity();
        entity.setId(domain.getId());
        entity.setUserId(domain.getUserId());
        entity.setActionType(domain.getActionType());
        entity.setEntityType(domain.getEntityType());
        entity.setEntityId(domain.getEntityId());
        entity.setIpAddress(domain.getIpAddress());
        entity.setUserAgent(domain.getUserAgent());
        entity.setRequestMethod(domain.getRequestMethod());
        entity.setRequestUrl(domain.getRequestUrl());
        entity.setOldValues(domain.getOldValues());
        entity.setNewValues(domain.getNewValues());
        entity.setDescription(domain.getDescription());
        entity.setStatus(domain.getStatus() != null ? domain.getStatus() : AuditLog.Status.SUCCESS);
        entity.setCreatedAt(domain.getCreatedAt());
        return entity;
    }
}
