package com.ecopizza.ordering.infrastructure.out.persistence.repository;

import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.infrastructure.out.persistence.entity.OrderJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface OrderJpaRepository extends JpaRepository<OrderJpaEntity, Integer> {
    List<OrderJpaEntity> findByUserId(Integer userId);

    List<OrderJpaEntity> findByStatus(Order.OrderStatus status);

    long countByUserId(Integer userId);

    List<OrderJpaEntity> findTop100ByOrderByCreatedAtDesc();

    List<OrderJpaEntity> findTop150ByStatusNotOrderByCreatedAtDesc(Order.OrderStatus status);

    List<OrderJpaEntity> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    List<OrderJpaEntity> findByCreatedAtGreaterThanEqual(LocalDateTime start);

    List<OrderJpaEntity> findByCreatedAtLessThanEqual(LocalDateTime end);
}
