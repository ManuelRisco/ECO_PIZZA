package com.ecopizza.identity.infrastructure.out.persistence.adapter;

import com.ecopizza.identity.domain.model.SessionLog;
import com.ecopizza.identity.domain.port.out.SessionLogRepositoryPort;
import com.ecopizza.identity.infrastructure.out.persistence.mapper.SessionLogPersistenceMapper;
import com.ecopizza.identity.infrastructure.out.persistence.repository.SessionLogJpaRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class SessionLogPersistenceAdapter implements SessionLogRepositoryPort {

    private final SessionLogJpaRepository jpaRepository;
    private final SessionLogPersistenceMapper mapper;

    public SessionLogPersistenceAdapter(SessionLogJpaRepository jpaRepository, SessionLogPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public SessionLog save(SessionLog sessionLog) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(sessionLog)));
    }

    @Override
    public Optional<SessionLog> findById(Long id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<SessionLog> findBySessionToken(String sessionToken) {
        return jpaRepository.findBySessionToken(sessionToken).map(mapper::toDomain);
    }

    @Override
    public List<SessionLog> findByUserIdAndIsActiveTrue(Integer userId) {
        return jpaRepository.findByUserIdAndIsActiveTrue(userId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<SessionLog> findByIsActiveTrueOrderByLoginTimeDesc() {
        return jpaRepository.findByIsActiveTrueOrderByLoginTimeDesc().stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<SessionLog> findTop100ByIsActiveTrueOrderByLoginTimeDesc() {
        return jpaRepository.findTop100ByIsActiveTrueOrderByLoginTimeDesc().stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<SessionLog> findByUserIdOrderByLoginTimeDesc(Integer userId) {
        return jpaRepository.findByUserIdOrderByLoginTimeDesc(userId).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<SessionLog> findByLoginTimeBetween(LocalDateTime start, LocalDateTime end) {
        return jpaRepository.findByLoginTimeBetween(start, end).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<SessionLog> findByIpAddress(String ipAddress) {
        return jpaRepository.findByIpAddress(ipAddress).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<SessionLog> findByUserIdAndIpAddress(Integer userId, String ipAddress) {
        return jpaRepository.findByUserIdAndIpAddress(userId, ipAddress).stream().map(mapper::toDomain).toList();
    }

    @Override
    public Long countByUserIdAndIsActiveTrue(Integer userId) {
        return jpaRepository.countByUserIdAndIsActiveTrue(userId);
    }

    @Override
    public List<SessionLog> findLongActiveSessions(LocalDateTime thresholdTime) {
        return jpaRepository.findLongActiveSessions(thresholdTime).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<SessionLog> findByLogoutReason(SessionLog.LogoutReason logoutReason) {
        return jpaRepository.findByLogoutReason(logoutReason).stream().map(mapper::toDomain).toList();
    }

    @Override
    public Optional<SessionLog> findFirstByUserIdOrderByLoginTimeDesc(Integer userId) {
        return jpaRepository.findFirstByUserIdOrderByLoginTimeDesc(userId).map(mapper::toDomain);
    }

    @Override
    public Long countSessionsByUserSince(Integer userId, LocalDateTime since) {
        return jpaRepository.countSessionsByUserSince(userId, since);
    }
}
