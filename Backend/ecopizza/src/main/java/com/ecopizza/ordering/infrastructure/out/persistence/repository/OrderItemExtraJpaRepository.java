package com.ecopizza.ordering.infrastructure.out.persistence.repository;

import com.ecopizza.ordering.infrastructure.out.persistence.entity.OrderItemExtraJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderItemExtraJpaRepository extends JpaRepository<OrderItemExtraJpaEntity, Integer> {
    List<OrderItemExtraJpaEntity> findByOrderItemId(Integer orderItemId);

    void deleteByOrderItemId(Integer orderItemId);
}
