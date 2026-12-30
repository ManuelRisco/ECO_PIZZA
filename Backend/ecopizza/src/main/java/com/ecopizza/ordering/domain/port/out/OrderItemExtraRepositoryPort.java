package com.ecopizza.ordering.domain.port.out;

import com.ecopizza.ordering.domain.model.OrderItemExtra;

import java.util.List;
import java.util.Optional;

public interface OrderItemExtraRepositoryPort {

    List<OrderItemExtra> findAll();

    Optional<OrderItemExtra> findById(Integer id);

    List<OrderItemExtra> findByOrderItemId(Integer orderItemId);

    OrderItemExtra save(OrderItemExtra extra);

    void deleteByOrderItemId(Integer orderItemId);

    void deleteById(Integer id);
}
