package com.ecopizza.ordering.domain.port.out;

import com.ecopizza.ordering.domain.model.Order;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface OrderRepositoryPort {

    Order save(Order order);

    Optional<Order> findById(Integer id);

    boolean existsById(Integer id);

    void deleteById(Integer id);

    List<Order> findAll();

    List<Order> findByUserId(Integer userId);

    List<Order> findByStatus(Order.OrderStatus status);

    long countByUserId(Integer userId);

    List<Order> findTop100ByOrderByCreatedAtDesc();

    List<Order> findTop150ByStatusNotOrderByCreatedAtDesc(Order.OrderStatus status);

    List<Order> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);

    List<Order> findByCreatedAtGreaterThanEqual(LocalDateTime start);

    List<Order> findByCreatedAtLessThanEqual(LocalDateTime end);
}
