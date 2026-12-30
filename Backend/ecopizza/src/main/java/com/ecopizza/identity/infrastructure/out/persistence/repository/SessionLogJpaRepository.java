package com.ecopizza.identity.infrastructure.out.persistence.repository;

import com.ecopizza.identity.domain.model.SessionLog;
import com.ecopizza.identity.infrastructure.out.persistence.entity.SessionLogJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SessionLogJpaRepository extends JpaRepository<SessionLogJpaEntity, Long> {

    Optional<SessionLogJpaEntity> findBySessionToken(String sessionToken);

    List<SessionLogJpaEntity> findByUserIdAndIsActiveTrue(Integer userId);

    List<SessionLogJpaEntity> findByIsActiveTrueOrderByLoginTimeDesc();

    List<SessionLogJpaEntity> findTop100ByIsActiveTrueOrderByLoginTimeDesc();

    List<SessionLogJpaEntity> findByUserIdOrderByLoginTimeDesc(Integer userId);

    List<SessionLogJpaEntity> findByLoginTimeBetween(LocalDateTime start, LocalDateTime end);

    List<SessionLogJpaEntity> findByIpAddress(String ipAddress);

    List<SessionLogJpaEntity> findByUserIdAndIpAddress(Integer userId, String ipAddress);

    Long countByUserIdAndIsActiveTrue(Integer userId);

    @Query("SELECT s FROM SessionLogJpaEntity s WHERE s.isActive = true AND s.loginTime < :thresholdTime")
    List<SessionLogJpaEntity> findLongActiveSessions(@Param("thresholdTime") LocalDateTime thresholdTime);

    List<SessionLogJpaEntity> findByLogoutReason(SessionLog.LogoutReason logoutReason);

    Optional<SessionLogJpaEntity> findFirstByUserIdOrderByLoginTimeDesc(Integer userId);

    @Query("SELECT COUNT(s) FROM SessionLogJpaEntity s WHERE s.userId = :userId AND s.loginTime >= :since")
    Long countSessionsByUserSince(@Param("userId") Integer userId, @Param("since") LocalDateTime since);
}
