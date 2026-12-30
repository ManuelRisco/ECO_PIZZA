package com.ecopizza.catalog.infrastructure.out.acl;

import com.ecopizza.catalog.application.port.out.PromotionCustomerHistoryPort;
import com.ecopizza.ordering.domain.port.out.OrderRepositoryPort;
import org.springframework.stereotype.Component;

@Component
public class PromotionCustomerHistoryAclAdapter implements PromotionCustomerHistoryPort {

    private final OrderRepositoryPort orderRepositoryPort;

    public PromotionCustomerHistoryAclAdapter(OrderRepositoryPort orderRepositoryPort) {
        this.orderRepositoryPort = orderRepositoryPort;
    }

    @Override
    public long countOrdersByUserId(Integer userId) {
        return orderRepositoryPort.countByUserId(userId);
    }
}
