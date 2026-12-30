package com.ecopizza.ordering.infrastructure.out.persistence.adapter;

import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.domain.port.out.OrderItemRepositoryPort;
import com.ecopizza.ordering.infrastructure.out.persistence.mapper.OrderItemPersistenceMapper;
import com.ecopizza.ordering.infrastructure.out.persistence.repository.OrderItemJpaRepository;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Component
public class OrderItemPersistenceAdapter implements OrderItemRepositoryPort {

    private final OrderItemJpaRepository orderItemJpaRepository;

    public OrderItemPersistenceAdapter(OrderItemJpaRepository orderItemJpaRepository) {
        this.orderItemJpaRepository = orderItemJpaRepository;
    }

    @Override
    public List<OrderItem> findAll() {
        return orderItemJpaRepository.findAll().stream().map(OrderItemPersistenceMapper::toDomain).toList();
    }

    @Override
    public Optional<OrderItem> findById(Integer id) {
        return orderItemJpaRepository.findById(id).map(OrderItemPersistenceMapper::toDomain);
    }

    @Override
    public List<OrderItem> findByOrderId(Integer orderId) {
        return orderItemJpaRepository.findByOrderId(orderId).stream().map(OrderItemPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<OrderItem> findByOrderIdIn(Collection<Integer> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return List.of();
        }
        return orderItemJpaRepository.findByOrderIdIn(orderIds).stream().map(OrderItemPersistenceMapper::toDomain).toList();
    }

    @Override
    public OrderItem save(OrderItem item) {
        return OrderItemPersistenceMapper.toDomain(
                orderItemJpaRepository.save(OrderItemPersistenceMapper.toEntity(item)));
    }

    @Override
    public boolean existsById(Integer id) {
        return orderItemJpaRepository.existsById(id);
    }

    @Override
    public void deleteById(Integer id) {
        orderItemJpaRepository.deleteById(id);
    }
}
