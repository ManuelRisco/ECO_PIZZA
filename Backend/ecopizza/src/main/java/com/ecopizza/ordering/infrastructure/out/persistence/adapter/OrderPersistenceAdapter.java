package com.ecopizza.ordering.infrastructure.out.persistence.adapter;

import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.port.out.OrderRepositoryPort;
import com.ecopizza.ordering.infrastructure.out.persistence.mapper.OrderPersistenceMapper;
import com.ecopizza.ordering.infrastructure.out.persistence.repository.OrderJpaRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class OrderPersistenceAdapter implements OrderRepositoryPort {

    private final OrderJpaRepository orderJpaRepository;

    public OrderPersistenceAdapter(OrderJpaRepository orderJpaRepository) {
        this.orderJpaRepository = orderJpaRepository;
    }

    @Override
    public Order save(Order order) {
        return OrderPersistenceMapper.toDomain(
                orderJpaRepository.saveAndFlush(OrderPersistenceMapper.toEntity(order)));
    }

    @Override
    public Optional<Order> findById(Integer id) {
        return orderJpaRepository.findById(id).map(OrderPersistenceMapper::toDomain);
    }

    @Override
    public boolean existsById(Integer id) {
        return orderJpaRepository.existsById(id);
    }

    @Override
    public void deleteById(Integer id) {
        orderJpaRepository.deleteById(id);
    }

    @Override
    public List<Order> findAll() {
        return orderJpaRepository.findAll().stream().map(OrderPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<Order> findByUserId(Integer userId) {
        return orderJpaRepository.findByUserId(userId).stream().map(OrderPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<Order> findByStatus(Order.OrderStatus status) {
        return orderJpaRepository.findByStatus(status).stream().map(OrderPersistenceMapper::toDomain).toList();
    }

    @Override
    public long countByUserId(Integer userId) {
        return orderJpaRepository.countByUserId(userId);
    }

    @Override
    public List<Order> findTop100ByOrderByCreatedAtDesc() {
        return orderJpaRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(OrderPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<Order> findTop150ByStatusNotOrderByCreatedAtDesc(Order.OrderStatus status) {
        return orderJpaRepository.findTop150ByStatusNotOrderByCreatedAtDesc(status).stream()
                .map(OrderPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<Order> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end) {
        return orderJpaRepository.findByCreatedAtBetween(start, end).stream()
                .map(OrderPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<Order> findByCreatedAtGreaterThanEqual(LocalDateTime start) {
        return orderJpaRepository.findByCreatedAtGreaterThanEqual(start).stream()
                .map(OrderPersistenceMapper::toDomain).toList();
    }

    @Override
    public List<Order> findByCreatedAtLessThanEqual(LocalDateTime end) {
        return orderJpaRepository.findByCreatedAtLessThanEqual(end).stream()
                .map(OrderPersistenceMapper::toDomain).toList();
    }
}
