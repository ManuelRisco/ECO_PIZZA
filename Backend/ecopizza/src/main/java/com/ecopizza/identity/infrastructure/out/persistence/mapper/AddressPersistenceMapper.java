package com.ecopizza.identity.infrastructure.out.persistence.mapper;

import com.ecopizza.identity.domain.model.Address;
import com.ecopizza.identity.infrastructure.out.persistence.entity.AddressJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class AddressPersistenceMapper {

    public Address toDomain(AddressJpaEntity entity) {
        if (entity == null) {
            return null;
        }
        return new Address(
                entity.getId(),
                entity.getUserId(),
                entity.getLine1(),
                entity.getCity(),
                entity.getDistrict(),
                entity.getReference(),
                entity.getIsDefault(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getDeletedAt()
        );
    }

    public AddressJpaEntity toEntity(Address domain) {
        if (domain == null) {
            return null;
        }
        AddressJpaEntity entity = new AddressJpaEntity();
        entity.setId(domain.getId());
        entity.setUserId(domain.getUserId());
        entity.setLine1(domain.getLine1());
        entity.setCity(domain.getCity());
        entity.setDistrict(domain.getDistrict());
        entity.setReference(domain.getReference());
        entity.setIsDefault(domain.getIsDefault());
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setUpdatedAt(domain.getUpdatedAt());
        entity.setDeletedAt(domain.getDeletedAt());
        return entity;
    }
}
