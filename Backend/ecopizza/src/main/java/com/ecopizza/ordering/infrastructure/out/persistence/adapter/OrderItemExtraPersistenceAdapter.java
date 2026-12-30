package com.ecopizza.ordering.infrastructure.out.persistence.adapter;

import com.ecopizza.ordering.domain.model.OrderItemExtra;
import com.ecopizza.ordering.domain.port.out.OrderItemExtraRepositoryPort;
import com.ecopizza.ordering.infrastructure.out.persistence.mapper.OrderItemExtraPersistenceMapper;
import com.ecopizza.ordering.infrastructure.out.persistence.repository.OrderItemExtraJpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
public class OrderItemExtraPersistenceAdapter implements OrderItemExtraRepositoryPort {

    private final OrderItemExtraJpaRepository orderItemExtraJpaRepository;

    public OrderItemExtraPersistenceAdapter(OrderItemExtraJpaRepository orderItemExtraJpaRepository) {
        this.orderItemExtraJpaRepository = orderItemExtraJpaRepository;
    }

    @Override
    public List<OrderItemExtra> findAll() {
        return orderItemExtraJpaRepository.findAll().stream().map(OrderItemExtraPersistenceMapper::toDomain).toList();
    }

    @Override
    public Optional<OrderItemExtra> findById(Integer id) {
        return orderItemExtraJpaRepository.findById(id).map(OrderItemExtraPersistenceMapper::toDomain);
    }

    @Override
    public List<OrderItemExtra> findByOrderItemId(Integer orderItemId) {
        return orderItemExtraJpaRepository.findByOrderItemId(orderItemId).stream()
                .map(OrderItemExtraPersistenceMapper::toDomain).toList();
    }

    @Override
    public OrderItemExtra save(OrderItemExtra extra) {
        return OrderItemExtraPersistenceMapper.toDomain(
                orderItemExtraJpaRepository.save(OrderItemExtraPersistenceMapper.toEntity(extra)));
    }

    @Override
    @Transactional
    public void deleteByOrderItemId(Integer orderItemId) {
        orderItemExtraJpaRepository.deleteByOrderItemId(orderItemId);
    }

    @Override
    public void deleteById(Integer id) {
        orderItemExtraJpaRepository.deleteById(id);
    }
}
