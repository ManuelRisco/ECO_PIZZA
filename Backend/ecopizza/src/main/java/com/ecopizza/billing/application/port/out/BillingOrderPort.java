package com.ecopizza.billing.application.port.out;

import com.ecopizza.ordering.domain.model.Order;

import java.util.Optional;

public interface BillingOrderPort {

    Optional<Order> findOrderById(Integer orderId);

    Order saveOrder(Order order);
}
