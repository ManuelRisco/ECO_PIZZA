package com.ecopizza.payments.infrastructure.out.persistence.mapper;

import com.ecopizza.payments.domain.model.PaymentMethod;
import com.ecopizza.payments.infrastructure.out.persistence.entity.PaymentMethodJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class PaymentMethodPersistenceMapper {

    public PaymentMethod toDomain(PaymentMethodJpaEntity entity) {
        if (entity == null) {
            return null;
        }
        return new PaymentMethod(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                entity.isActive(),
                entity.getDisplayOrder(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getDeletedAt()
        );
    }

    public PaymentMethodJpaEntity toEntity(PaymentMethod domain) {
        if (domain == null) {
            return null;
        }
        PaymentMethodJpaEntity entity = new PaymentMethodJpaEntity();
        entity.setId(domain.getId());
        entity.setName(domain.getName());
        entity.setDescription(domain.getDescription());
        entity.setActive(domain.isActive());
        entity.setDisplayOrder(domain.getDisplayOrder());
        if (domain.getCreatedAt() != null) {
            entity.setCreatedAt(domain.getCreatedAt());
        }
        if (domain.getUpdatedAt() != null) {
            entity.setUpdatedAt(domain.getUpdatedAt());
        }
        entity.setDeletedAt(domain.getDeletedAt());
        return entity;
    }
}
