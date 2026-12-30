package com.ecopizza.payments.infrastructure.out.persistence.mapper;

import com.ecopizza.payments.domain.model.Payment;
import com.ecopizza.payments.infrastructure.out.persistence.entity.PaymentJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class PaymentPersistenceMapper {

    public Payment toDomain(PaymentJpaEntity entity) {
        if (entity == null) {
            return null;
        }
        return new Payment(
                entity.getId(),
                entity.getOrderId(),
                entity.getAmount(),
                entity.getPaymentMethodId(),
                entity.getStatus(),
                entity.getTransactionId(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public PaymentJpaEntity toEntity(Payment domain) {
        if (domain == null) {
            return null;
        }
        PaymentJpaEntity entity = new PaymentJpaEntity();
        entity.setId(domain.getId());
        entity.setOrderId(domain.getOrderId());
        entity.setAmount(domain.getAmount());
        entity.setPaymentMethodId(domain.getPaymentMethodId());
        entity.setStatus(domain.getStatus());
        entity.setTransactionId(domain.getTransactionId());
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setUpdatedAt(domain.getUpdatedAt());
        return entity;
    }
}
