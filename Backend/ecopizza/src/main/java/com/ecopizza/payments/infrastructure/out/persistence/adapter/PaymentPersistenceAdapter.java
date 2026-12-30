package com.ecopizza.payments.infrastructure.out.persistence.adapter;

import com.ecopizza.payments.domain.model.Payment;
import com.ecopizza.payments.domain.port.out.PaymentRepositoryPort;
import com.ecopizza.payments.infrastructure.out.persistence.mapper.PaymentPersistenceMapper;
import com.ecopizza.payments.infrastructure.out.persistence.repository.PaymentJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
public class PaymentPersistenceAdapter implements PaymentRepositoryPort {

    private final PaymentJpaRepository jpaRepository;
    private final PaymentPersistenceMapper mapper;

    public PaymentPersistenceAdapter(PaymentJpaRepository jpaRepository, PaymentPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public List<Payment> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public Optional<Payment> findById(Integer id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Payment> findByOrderId(Integer orderId) {
        return jpaRepository.findByOrderId(orderId).map(mapper::toDomain);
    }

    @Override
    public Payment save(Payment payment) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(payment)));
    }

    @Override
    public boolean existsById(Integer id) {
        return jpaRepository.existsById(id);
    }

    @Override
    public void deleteById(Integer id) {
        jpaRepository.deleteById(id);
    }

    @Override
    public boolean existsByPaymentMethodId(Integer paymentMethodId) {
        return jpaRepository.existsByPaymentMethodId(paymentMethodId);
    }

    @Override
    public Set<Integer> findPaymentMethodIdsInUse() {
        return jpaRepository.findPaymentMethodIdsInUse();
    }
}
