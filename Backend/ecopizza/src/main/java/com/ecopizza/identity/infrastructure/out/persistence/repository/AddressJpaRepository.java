package com.ecopizza.identity.infrastructure.out.persistence.repository;

import com.ecopizza.identity.infrastructure.out.persistence.entity.AddressJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AddressJpaRepository extends JpaRepository<AddressJpaEntity, Integer> {

    List<AddressJpaEntity> findByUserId(Integer userId);

    List<AddressJpaEntity> findByUserIdAndDeletedAtIsNull(Integer userId);

    Optional<AddressJpaEntity> findByIdAndDeletedAtIsNull(Integer id);
}
