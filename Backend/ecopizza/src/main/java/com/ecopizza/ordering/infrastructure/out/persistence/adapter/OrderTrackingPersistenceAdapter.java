package com.ecopizza.ordering.infrastructure.out.persistence.adapter;

import com.ecopizza.ordering.domain.model.OrderTracking;
import com.ecopizza.ordering.domain.port.out.OrderTrackingRepositoryPort;
import com.ecopizza.ordering.infrastructure.out.persistence.mapper.OrderTrackingPersistenceMapper;
import com.ecopizza.ordering.infrastructure.out.persistence.repository.OrderTrackingJpaRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class OrderTrackingPersistenceAdapter implements OrderTrackingRepositoryPort {

    private final OrderTrackingJpaRepository orderTrackingJpaRepository;

    public OrderTrackingPersistenceAdapter(OrderTrackingJpaRepository orderTrackingJpaRepository) {
        this.orderTrackingJpaRepository = orderTrackingJpaRepository;
    }

    @Override
    public List<OrderTracking> findAll() {
        return orderTrackingJpaRepository.findAll().stream()
                .map(OrderTrackingPersistenceMapper::toDomain).toList();
    }

    @Override
    public Optional<OrderTracking> findById(Integer id) {
        return orderTrackingJpaRepository.findById(id).map(OrderTrackingPersistenceMapper::toDomain);
    }

    @Override
    public List<OrderTracking> findByOrderId(Integer orderId) {
        return orderTrackingJpaRepository.findByOrderId(orderId).stream()
                .map(OrderTrackingPersistenceMapper::toDomain).toList();
    }

    @Override
    public OrderTracking save(OrderTracking tracking) {
        return OrderTrackingPersistenceMapper.toDomain(
                orderTrackingJpaRepository.save(OrderTrackingPersistenceMapper.toEntity(tracking)));
    }

    @Override
    public boolean existsById(Integer id) {
        return orderTrackingJpaRepository.existsById(id);
    }

    @Override
    public void deleteById(Integer id) {
        orderTrackingJpaRepository.deleteById(id);
    }
}
