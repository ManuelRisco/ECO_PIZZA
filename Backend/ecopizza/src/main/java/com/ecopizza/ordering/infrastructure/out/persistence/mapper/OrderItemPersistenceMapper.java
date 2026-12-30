package com.ecopizza.ordering.infrastructure.out.persistence.mapper;

import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.infrastructure.out.persistence.entity.OrderItemJpaEntity;

public final class OrderItemPersistenceMapper {

    private OrderItemPersistenceMapper() {
    }

    public static OrderItem toDomain(OrderItemJpaEntity e) {
        if (e == null) {
            return null;
        }
        return new OrderItem(
                e.getId(),
                e.getOrderId(),
                e.getPizzaId(),
                e.getExtraId(),
                e.getItemType(),
                e.getSizeId(),
                e.getQuantity(),
                e.getUnitPrice(),
                e.getSizeExtra(),
                e.getLineTotal(),
                e.getUnitCost(),
                e.getLineCost(),
                e.getCreatedAt(),
                e.getUpdatedAt()
        );
    }

    public static OrderItemJpaEntity toEntity(OrderItem d) {
        if (d == null) {
            return null;
        }
        OrderItemJpaEntity e = new OrderItemJpaEntity();
        e.setId(d.getId());
        e.setOrderId(d.getOrderId());
        e.setPizzaId(d.getPizzaId());
        e.setExtraId(d.getExtraId());
        e.setItemType(d.getItemType());
        e.setSizeId(d.getSizeId());
        e.setQuantity(d.getQuantity());
        e.setUnitPrice(d.getUnitPrice());
        e.setSizeExtra(d.getSizeExtra());
        e.setLineTotal(d.getLineTotal());
        e.setUnitCost(d.getUnitCost());
        e.setLineCost(d.getLineCost());
        e.setCreatedAt(d.getCreatedAt());
        e.setUpdatedAt(d.getUpdatedAt());
        return e;
    }
}
