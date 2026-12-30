package com.ecopizza.payments.infrastructure.out.persistence.adapter;

import com.ecopizza.payments.domain.model.PaymentMethod;
import com.ecopizza.payments.domain.port.out.PaymentMethodRepositoryPort;
import com.ecopizza.payments.infrastructure.out.persistence.mapper.PaymentMethodPersistenceMapper;
import com.ecopizza.payments.infrastructure.out.persistence.repository.PaymentMethodJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PaymentMethodPersistenceAdapter implements PaymentMethodRepositoryPort {

    private final PaymentMethodJpaRepository jpaRepository;
    private final PaymentMethodPersistenceMapper mapper;

    public PaymentMethodPersistenceAdapter(PaymentMethodJpaRepository jpaRepository,
                                           PaymentMethodPersistenceMapper mapper) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
    }

    @Override
    public List<PaymentMethod> findAll() {
        return jpaRepository.findAll().stream().map(mapper::toDomain).toList();
    }

    @Override
    public Optional<PaymentMethod> findById(Integer id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<PaymentMethod> findByDeletedAtIsNullOrderByDisplayOrderAsc() {
        return jpaRepository.findByDeletedAtIsNullOrderByDisplayOrderAsc().stream()
                .map(mapper::toDomain).toList();
    }

    @Override
    public List<PaymentMethod> findByActiveAndDeletedAtIsNullOrderByDisplayOrderAsc(boolean active) {
        return jpaRepository.findByActiveAndDeletedAtIsNullOrderByDisplayOrderAsc(active).stream()
                .map(mapper::toDomain).toList();
    }

    @Override
    public Optional<PaymentMethod> findByName(String name) {
        return jpaRepository.findByName(name).map(mapper::toDomain);
    }

    @Override
    public boolean existsByNameAndDeletedAtIsNull(String name) {
        return jpaRepository.existsByNameAndDeletedAtIsNull(name);
    }

    @Override
    public boolean existsByDisplayOrderAndDeletedAtIsNull(int displayOrder) {
        return jpaRepository.existsByDisplayOrderAndDeletedAtIsNull(displayOrder);
    }

    @Override
    public boolean existsByDisplayOrderAndDeletedAtIsNullAndIdNot(int displayOrder, Integer id) {
        return jpaRepository.existsByDisplayOrderAndDeletedAtIsNullAndIdNot(displayOrder, id);
    }

    @Override
    public PaymentMethod save(PaymentMethod paymentMethod) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(paymentMethod)));
    }
}
