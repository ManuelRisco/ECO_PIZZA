package com.ecopizza.ordering.domain.port.out;

import com.ecopizza.ordering.domain.model.OrderItem;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderItemRepositoryPort {

    List<OrderItem> findAll();

    Optional<OrderItem> findById(Integer id);

    List<OrderItem> findByOrderId(Integer orderId);

    List<OrderItem> findByOrderIdIn(Collection<Integer> orderIds);

    OrderItem save(OrderItem item);

    boolean existsById(Integer id);

    void deleteById(Integer id);
}
