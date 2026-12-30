package com.ecopizza.payments.infrastructure.out.persistence.repository;

import com.ecopizza.payments.infrastructure.out.persistence.entity.PaymentMethodJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentMethodJpaRepository extends JpaRepository<PaymentMethodJpaEntity, Integer> {

    List<PaymentMethodJpaEntity> findByDeletedAtIsNullOrderByDisplayOrderAsc();

    List<PaymentMethodJpaEntity> findByActiveAndDeletedAtIsNullOrderByDisplayOrderAsc(boolean isActive);

    Optional<PaymentMethodJpaEntity> findByName(String name);

    boolean existsByNameAndDeletedAtIsNull(String name);

    boolean existsByDisplayOrderAndDeletedAtIsNull(int displayOrder);

    boolean existsByDisplayOrderAndDeletedAtIsNullAndIdNot(int displayOrder, Integer id);
}
