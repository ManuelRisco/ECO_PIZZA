package com.ecopizza.catalog.infrastructure.out.persistence.mapper;

import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.SizeJpaEntity;

public final class SizePersistenceMapper {

    private SizePersistenceMapper() {
    }

    public static Size toDomain(SizeJpaEntity e) {
        if (e == null) {
            return null;
        }
        return new Size(
                e.getId(),
                e.getName(),
                e.getExtraCost(),
                e.getRecipeMultiplier(),
                e.getStockQuantity(),
                e.getMinStock(),
                e.getDescription(),
                e.getDisplayOrder(),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                e.getDeletedAt()
        );
    }

    public static SizeJpaEntity toEntity(Size d) {
        if (d == null) {
            return null;
        }
        SizeJpaEntity e = new SizeJpaEntity();
        e.setId(d.getId());
        e.setName(d.getName());
        e.setExtraCost(d.getExtraCost());
        e.setRecipeMultiplier(d.getRecipeMultiplier());
        e.setStockQuantity(d.getStockQuantity());
        e.setMinStock(d.getMinStock());
        e.setDescription(d.getDescription());
        e.setDisplayOrder(d.getDisplayOrder());
        e.setCreatedAt(d.getCreatedAt());
        e.setUpdatedAt(d.getUpdatedAt());
        e.setDeletedAt(d.getDeletedAt());
        return e;
    }
}
