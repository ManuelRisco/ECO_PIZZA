package com.ecopizza.catalog.infrastructure.out.persistence.repository;

import com.ecopizza.catalog.domain.model.Promotion;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.PromotionJpaEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PromotionJpaRepository extends JpaRepository<PromotionJpaEntity, Integer> {

    List<PromotionJpaEntity> findByDeletedAtIsNull();

    Page<PromotionJpaEntity> findByDeletedAtIsNull(Pageable pageable);

    Page<PromotionJpaEntity> findAll(Pageable pageable);

    Optional<PromotionJpaEntity> findByCodeAndDeletedAtIsNull(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM PromotionJpaEntity p WHERE p.code = :code AND p.deletedAt IS NULL")
    Optional<PromotionJpaEntity> findByCodeAndDeletedAtIsNullForUpdate(@Param("code") String code);

    Optional<PromotionJpaEntity> findByCode(String code);

    boolean existsByCodeAndDeletedAtIsNull(String code);

    @Query("SELECT p FROM PromotionJpaEntity p WHERE p.isActive = true " +
            "AND p.startDate <= :now AND p.endDate >= :now " +
            "AND p.deletedAt IS NULL " +
            "AND (p.usageLimit IS NULL OR p.usageCount < p.usageLimit)")
    List<PromotionJpaEntity> findActivePromotions(@Param("now") LocalDateTime now);

    @Query(value = "SELECT p FROM PromotionJpaEntity p WHERE p.isActive = true " +
            "AND p.startDate <= :now AND p.endDate >= :now " +
            "AND p.deletedAt IS NULL " +
            "AND (p.usageLimit IS NULL OR p.usageCount < p.usageLimit)",
            countQuery = "SELECT count(p) FROM PromotionJpaEntity p WHERE p.isActive = true " +
                    "AND p.startDate <= :now AND p.endDate >= :now " +
                    "AND p.deletedAt IS NULL " +
                    "AND (p.usageLimit IS NULL OR p.usageCount < p.usageLimit)")
    Page<PromotionJpaEntity> findActivePromotions(@Param("now") LocalDateTime now, Pageable pageable);

    @Query("SELECT p FROM PromotionJpaEntity p WHERE p.isActive = true " +
            "AND p.startDate <= :now AND p.endDate >= :now " +
            "AND p.applicableTo = :applicableTo " +
            "AND p.deletedAt IS NULL " +
            "AND (p.usageLimit IS NULL OR p.usageCount < p.usageLimit)")
    List<PromotionJpaEntity> findActivePromotionsByType(@Param("now") LocalDateTime now,
                                                        @Param("applicableTo") Promotion.ApplicableTo applicableTo);

    List<PromotionJpaEntity> findByIsActiveTrueAndDeletedAtIsNull();

    @Query("SELECT p FROM PromotionJpaEntity p WHERE p.deletedAt IS NULL " +
            "AND p.startDate >= :startDate AND p.endDate <= :endDate")
    List<PromotionJpaEntity> findByDateRange(@Param("startDate") LocalDateTime startDate,
                                             @Param("endDate") LocalDateTime endDate);

    @Query("SELECT p FROM PromotionJpaEntity p WHERE p.isActive = true " +
            "AND p.endDate BETWEEN :now AND :futureDate " +
            "AND p.deletedAt IS NULL")
    List<PromotionJpaEntity> findExpiringPromotions(@Param("now") LocalDateTime now,
                                                    @Param("futureDate") LocalDateTime futureDate);
}
