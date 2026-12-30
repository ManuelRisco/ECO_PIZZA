package com.ecopizza.identity.domain.port.out;

import com.ecopizza.identity.domain.model.SessionLog;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SessionLogRepositoryPort {

    SessionLog save(SessionLog sessionLog);

    Optional<SessionLog> findById(Long id);

    Optional<SessionLog> findBySessionToken(String sessionToken);

    List<SessionLog> findByUserIdAndIsActiveTrue(Integer userId);

    List<SessionLog> findByIsActiveTrueOrderByLoginTimeDesc();

    List<SessionLog> findTop100ByIsActiveTrueOrderByLoginTimeDesc();

    List<SessionLog> findByUserIdOrderByLoginTimeDesc(Integer userId);

    List<SessionLog> findByLoginTimeBetween(LocalDateTime start, LocalDateTime end);

    List<SessionLog> findByIpAddress(String ipAddress);

    List<SessionLog> findByUserIdAndIpAddress(Integer userId, String ipAddress);

    Long countByUserIdAndIsActiveTrue(Integer userId);

    List<SessionLog> findLongActiveSessions(LocalDateTime thresholdTime);

    List<SessionLog> findByLogoutReason(SessionLog.LogoutReason logoutReason);

    Optional<SessionLog> findFirstByUserIdOrderByLoginTimeDesc(Integer userId);

    Long countSessionsByUserSince(Integer userId, LocalDateTime since);
}
