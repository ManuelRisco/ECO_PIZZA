package com.ecopizza.ordering.infrastructure.out.persistence.repository;

import com.ecopizza.ordering.infrastructure.out.persistence.entity.OrderItemJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface OrderItemJpaRepository extends JpaRepository<OrderItemJpaEntity, Integer> {
    List<OrderItemJpaEntity> findByOrderId(Integer orderId);

    List<OrderItemJpaEntity> findByOrderIdIn(Collection<Integer> orderIds);
}
