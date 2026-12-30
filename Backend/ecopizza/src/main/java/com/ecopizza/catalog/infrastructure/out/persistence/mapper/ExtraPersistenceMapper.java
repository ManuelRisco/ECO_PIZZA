package com.ecopizza.catalog.infrastructure.out.persistence.mapper;

import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.ExtraJpaEntity;

public final class ExtraPersistenceMapper {

    private ExtraPersistenceMapper() {
    }

    public static Extra toDomain(ExtraJpaEntity e) {
        if (e == null) {
            return null;
        }
        return new Extra(
                e.getId(),
                e.getName(),
                e.getDescription(),
                e.getImageUrl(),
                e.getPrice(),
                e.getCategory(),
                e.getIsAvailable(),
                e.getDisplayOrder(),
                e.getStockQuantity(),
                e.getMinStock(),
                e.getUnitCost(),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                e.getDeletedAt()
        );
    }

    public static ExtraJpaEntity toEntity(Extra d) {
        if (d == null) {
            return null;
        }
        ExtraJpaEntity e = new ExtraJpaEntity();
        e.setId(d.getId());
        e.setName(d.getName());
        e.setDescription(d.getDescription());
        e.setImageUrl(d.getImageUrl());
        e.setPrice(d.getPrice());
        e.setCategory(d.getCategory());
        e.setIsAvailable(d.getIsAvailable());
        e.setDisplayOrder(d.getDisplayOrder());
        e.setStockQuantity(d.getStockQuantity());
        e.setMinStock(d.getMinStock());
        e.setUnitCost(d.getUnitCost());
        e.setCreatedAt(d.getCreatedAt());
        e.setUpdatedAt(d.getUpdatedAt());
        e.setDeletedAt(d.getDeletedAt());
        return e;
    }
}
