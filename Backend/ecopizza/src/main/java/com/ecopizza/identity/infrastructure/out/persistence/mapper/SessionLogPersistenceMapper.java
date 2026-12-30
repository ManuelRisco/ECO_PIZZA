package com.ecopizza.identity.infrastructure.out.persistence.mapper;

import com.ecopizza.identity.domain.model.SessionLog;
import com.ecopizza.identity.infrastructure.out.persistence.entity.SessionLogJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class SessionLogPersistenceMapper {

    public SessionLog toDomain(SessionLogJpaEntity entity) {
        if (entity == null) {
            return null;
        }
        return new SessionLog(
                entity.getId(),
                entity.getUserId(),
                entity.getSessionToken(),
                entity.getLoginTime(),
                entity.getLogoutTime(),
                entity.getIpAddress(),
                entity.getUserAgent(),
                entity.getDeviceType(),
                entity.getBrowser(),
                entity.getLocation(),
                entity.getIsActive(),
                entity.getLogoutReason(),
                entity.getCreatedAt()
        );
    }

    public SessionLogJpaEntity toEntity(SessionLog domain) {
        if (domain == null) {
            return null;
        }
        SessionLogJpaEntity entity = new SessionLogJpaEntity();
        entity.setId(domain.getId());
        entity.setUserId(domain.getUserId());
        entity.setSessionToken(domain.getSessionToken());
        entity.setLoginTime(domain.getLoginTime());
        entity.setLogoutTime(domain.getLogoutTime());
        entity.setIpAddress(domain.getIpAddress());
        entity.setUserAgent(domain.getUserAgent());
        entity.setDeviceType(domain.getDeviceType());
        entity.setBrowser(domain.getBrowser());
        entity.setLocation(domain.getLocation());
        entity.setIsActive(domain.getIsActive() != null ? domain.getIsActive() : true);
        entity.setLogoutReason(domain.getLogoutReason());
        entity.setCreatedAt(domain.getCreatedAt());
        return entity;
    }
}
