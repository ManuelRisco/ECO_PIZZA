package com.ecopizza.billing.infrastructure.out.acl;

import com.ecopizza.billing.application.port.out.BillingOrderPort;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.port.out.OrderRepositoryPort;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class BillingOrderAclAdapter implements BillingOrderPort {

    private final OrderRepositoryPort orderRepositoryPort;

    public BillingOrderAclAdapter(OrderRepositoryPort orderRepositoryPort) {
        this.orderRepositoryPort = orderRepositoryPort;
    }

    @Override
    public Optional<Order> findOrderById(Integer orderId) {
        return orderRepositoryPort.findById(orderId);
    }

    @Override
    public Order saveOrder(Order order) {
        return orderRepositoryPort.save(order);
    }
}
