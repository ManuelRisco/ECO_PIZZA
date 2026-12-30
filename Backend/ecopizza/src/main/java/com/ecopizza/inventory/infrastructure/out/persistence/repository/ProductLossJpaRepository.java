package com.ecopizza.inventory.infrastructure.out.persistence.repository;

import com.ecopizza.inventory.infrastructure.out.persistence.entity.ProductLossJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface ProductLossJpaRepository extends JpaRepository<ProductLossJpaEntity, Integer> {
    List<ProductLossJpaEntity> findAllByOrderByLossDateDesc();

    List<ProductLossJpaEntity> findByLossDateBetweenOrderByLossDateDesc(LocalDateTime start, LocalDateTime end);

    List<ProductLossJpaEntity> findByLossDateGreaterThanEqualOrderByLossDateDesc(LocalDateTime start);

    List<ProductLossJpaEntity> findByLossDateLessThanEqualOrderByLossDateDesc(LocalDateTime end);

    List<ProductLossJpaEntity> findByOrderId(Integer orderId);
}
