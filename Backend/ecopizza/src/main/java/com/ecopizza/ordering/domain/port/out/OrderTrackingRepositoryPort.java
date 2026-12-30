package com.ecopizza.ordering.domain.port.out;

import com.ecopizza.ordering.domain.model.OrderTracking;

import java.util.List;
import java.util.Optional;

public interface OrderTrackingRepositoryPort {

    List<OrderTracking> findAll();

    Optional<OrderTracking> findById(Integer id);

    List<OrderTracking> findByOrderId(Integer orderId);

    OrderTracking save(OrderTracking tracking);

    boolean existsById(Integer id);

    void deleteById(Integer id);
}
