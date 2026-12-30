package com.ecopizza.inventory.infrastructure.out.persistence.mapper;

import com.ecopizza.inventory.domain.model.StockMovement;
import com.ecopizza.inventory.infrastructure.out.persistence.entity.StockMovementJpaEntity;

public final class StockMovementPersistenceMapper {

    private StockMovementPersistenceMapper() {
    }

    public static StockMovement toDomain(StockMovementJpaEntity e) {
        if (e == null) {
            return null;
        }
        return new StockMovement(
                e.getId(),
                e.getItemType(),
                e.getIngredientId(),
                e.getExtraId(),
                e.getSizeId(),
                e.getMovementType(),
                e.getQuantity(),
                e.getPreviousStock(),
                e.getNewStock(),
                e.getUnitCost(),
                e.getTotalCost(),
                e.getReferenceType(),
                e.getReferenceId(),
                e.getReason(),
                e.getUserId(),
                e.getCreatedAt()
        );
    }

    public static StockMovementJpaEntity toEntity(StockMovement d) {
        if (d == null) {
            return null;
        }
        StockMovementJpaEntity e = new StockMovementJpaEntity();
        e.setId(d.getId());
        e.setItemType(d.getItemType());
        e.setIngredientId(d.getIngredientId());
        e.setExtraId(d.getExtraId());
        e.setSizeId(d.getSizeId());
        e.setMovementType(d.getMovementType());
        e.setQuantity(d.getQuantity());
        e.setPreviousStock(d.getPreviousStock());
        e.setNewStock(d.getNewStock());
        e.setUnitCost(d.getUnitCost());
        e.setTotalCost(d.getTotalCost());
        e.setReferenceType(d.getReferenceType());
        e.setReferenceId(d.getReferenceId());
        e.setReason(d.getReason());
        e.setUserId(d.getUserId());
        e.setCreatedAt(d.getCreatedAt());
        return e;
    }
}
