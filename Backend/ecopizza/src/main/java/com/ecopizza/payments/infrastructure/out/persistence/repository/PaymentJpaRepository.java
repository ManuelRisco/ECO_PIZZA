package com.ecopizza.payments.infrastructure.out.persistence.repository;

import com.ecopizza.payments.infrastructure.out.persistence.entity.PaymentJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.Set;

public interface PaymentJpaRepository extends JpaRepository<PaymentJpaEntity, Integer> {

    Optional<PaymentJpaEntity> findByOrderId(Integer orderId);

    boolean existsByPaymentMethodId(Integer paymentMethodId);

    @Query("SELECT DISTINCT p.paymentMethodId FROM PaymentJpaEntity p WHERE p.paymentMethodId IS NOT NULL")
    Set<Integer> findPaymentMethodIdsInUse();
}
