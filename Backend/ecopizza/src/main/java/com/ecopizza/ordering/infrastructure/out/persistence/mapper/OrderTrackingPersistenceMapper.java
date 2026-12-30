package com.ecopizza.ordering.infrastructure.out.persistence.mapper;

import com.ecopizza.ordering.domain.model.OrderTracking;
import com.ecopizza.ordering.infrastructure.out.persistence.entity.OrderTrackingJpaEntity;

public final class OrderTrackingPersistenceMapper {

    private OrderTrackingPersistenceMapper() {
    }

    public static OrderTracking toDomain(OrderTrackingJpaEntity e) {
        if (e == null) {
            return null;
        }
        return new OrderTracking(
                e.getId(),
                e.getOrderId(),
                e.getStatus(),
                e.getDescription(),
                e.getCreatedAt()
        );
    }

    public static OrderTrackingJpaEntity toEntity(OrderTracking d) {
        if (d == null) {
            return null;
        }
        OrderTrackingJpaEntity e = new OrderTrackingJpaEntity();
        e.setId(d.getId());
        e.setOrderId(d.getOrderId());
        e.setStatus(d.getStatus());
        e.setDescription(d.getDescription());
        e.setCreatedAt(d.getCreatedAt());
        return e;
    }
}
