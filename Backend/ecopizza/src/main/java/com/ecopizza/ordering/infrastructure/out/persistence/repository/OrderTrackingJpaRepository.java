package com.ecopizza.ordering.infrastructure.out.persistence.repository;

import com.ecopizza.ordering.infrastructure.out.persistence.entity.OrderTrackingJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderTrackingJpaRepository extends JpaRepository<OrderTrackingJpaEntity, Integer> {
    List<OrderTrackingJpaEntity> findByOrderId(Integer orderId);
}
