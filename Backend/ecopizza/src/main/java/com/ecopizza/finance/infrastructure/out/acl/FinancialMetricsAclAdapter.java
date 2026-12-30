package com.ecopizza.finance.infrastructure.out.acl;

import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.catalog.domain.port.out.ExtraRepositoryPort;
import com.ecopizza.catalog.domain.port.out.PizzaRepositoryPort;
import com.ecopizza.catalog.domain.port.out.SizeRepositoryPort;
import com.ecopizza.finance.application.port.out.FinancialMetricsReadPort;
import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.inventory.domain.port.out.ProductLossRepositoryPort;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.domain.port.out.OrderItemRepositoryPort;
import com.ecopizza.ordering.domain.port.out.OrderRepositoryPort;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

@Component
public class FinancialMetricsAclAdapter implements FinancialMetricsReadPort {

    private final OrderRepositoryPort orderRepositoryPort;
    private final OrderItemRepositoryPort orderItemRepositoryPort;
    private final ProductLossRepositoryPort productLossRepositoryPort;
    private final PizzaRepositoryPort pizzaRepositoryPort;
    private final ExtraRepositoryPort extraRepositoryPort;
    private final SizeRepositoryPort sizeRepositoryPort;

    public FinancialMetricsAclAdapter(OrderRepositoryPort orderRepositoryPort,
                                      OrderItemRepositoryPort orderItemRepositoryPort,
                                      ProductLossRepositoryPort productLossRepositoryPort,
                                      PizzaRepositoryPort pizzaRepositoryPort,
                                      ExtraRepositoryPort extraRepositoryPort,
                                      SizeRepositoryPort sizeRepositoryPort) {
        this.orderRepositoryPort = orderRepositoryPort;
        this.orderItemRepositoryPort = orderItemRepositoryPort;
        this.productLossRepositoryPort = productLossRepositoryPort;
        this.pizzaRepositoryPort = pizzaRepositoryPort;
        this.extraRepositoryPort = extraRepositoryPort;
        this.sizeRepositoryPort = sizeRepositoryPort;
    }

    @Override
    public List<Order> findOrdersInRange(LocalDateTime start, LocalDateTime end) {
        if (start != null && end != null) {
            return orderRepositoryPort.findByCreatedAtBetween(start, end);
        }
        if (start != null) {
            return orderRepositoryPort.findByCreatedAtGreaterThanEqual(start);
        }
        if (end != null) {
            return orderRepositoryPort.findByCreatedAtLessThanEqual(end);
        }
        return orderRepositoryPort.findAll();
    }

    @Override
    public List<OrderItem> findOrderItemsByOrderIds(Collection<Integer> orderIds) {
        if (orderIds == null || orderIds.isEmpty()) {
            return List.of();
        }
        return orderItemRepositoryPort.findByOrderIdIn(orderIds);
    }

    @Override
    public List<ProductLoss> findProductLossesInRange(LocalDateTime start, LocalDateTime end) {
        if (start != null && end != null) {
            return productLossRepositoryPort.findByLossDateBetweenOrderByLossDateDesc(start, end);
        }
        if (start != null) {
            return productLossRepositoryPort.findByLossDateGreaterThanEqualOrderByLossDateDesc(start);
        }
        if (end != null) {
            return productLossRepositoryPort.findByLossDateLessThanEqualOrderByLossDateDesc(end);
        }
        return productLossRepositoryPort.findAllByOrderByLossDateDesc();
    }

    @Override
    public List<Pizza> findAllPizzas() {
        return pizzaRepositoryPort.findAll();
    }

    @Override
    public List<Extra> findAllExtras() {
        return extraRepositoryPort.findAll();
    }

    @Override
    public List<Size> findAllSizes() {
        return sizeRepositoryPort.findAll();
    }
}
