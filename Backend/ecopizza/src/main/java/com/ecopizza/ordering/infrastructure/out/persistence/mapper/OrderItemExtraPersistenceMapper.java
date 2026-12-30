package com.ecopizza.ordering.infrastructure.out.persistence.mapper;

import com.ecopizza.ordering.domain.model.OrderItemExtra;
import com.ecopizza.ordering.infrastructure.out.persistence.entity.OrderItemExtraJpaEntity;

public final class OrderItemExtraPersistenceMapper {

    private OrderItemExtraPersistenceMapper() {
    }

    public static OrderItemExtra toDomain(OrderItemExtraJpaEntity e) {
        if (e == null) {
            return null;
        }
        return new OrderItemExtra(
                e.getId(),
                e.getOrderItemId(),
                e.getIngredientId(),
                e.getIngredientName(),
                e.getExtraCost(),
                e.getCreatedAt()
        );
    }

    public static OrderItemExtraJpaEntity toEntity(OrderItemExtra d) {
        if (d == null) {
            return null;
        }
        OrderItemExtraJpaEntity e = new OrderItemExtraJpaEntity();
        e.setId(d.getId());
        e.setOrderItemId(d.getOrderItemId());
        e.setIngredientId(d.getIngredientId());
        e.setIngredientName(d.getIngredientName());
        e.setExtraCost(d.getExtraCost());
        e.setCreatedAt(d.getCreatedAt());
        return e;
    }
}
