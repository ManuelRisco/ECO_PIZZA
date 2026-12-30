package com.ecopizza.catalog.infrastructure.out.persistence.mapper;

import com.ecopizza.catalog.domain.model.Category;
import com.ecopizza.catalog.infrastructure.out.persistence.entity.CategoryJpaEntity;

public final class CategoryPersistenceMapper {

    private CategoryPersistenceMapper() {
    }

    public static Category toDomain(CategoryJpaEntity e) {
        if (e == null) {
            return null;
        }
        return new Category(
                e.getId(),
                e.getName(),
                e.getDescription(),
                e.getDisplayOrder(),
                e.getCreatedAt(),
                e.getUpdatedAt(),
                e.getDeletedAt()
        );
    }

    public static CategoryJpaEntity toEntity(Category d) {
        if (d == null) {
            return null;
        }
        CategoryJpaEntity e = new CategoryJpaEntity();
        e.setId(d.getId());
        e.setName(d.getName());
        e.setDescription(d.getDescription());
        e.setDisplayOrder(d.getDisplayOrder() != null ? d.getDisplayOrder() : 0);
        e.setCreatedAt(d.getCreatedAt());
        e.setUpdatedAt(d.getUpdatedAt());
        e.setDeletedAt(d.getDeletedAt());
        return e;
    }
}
