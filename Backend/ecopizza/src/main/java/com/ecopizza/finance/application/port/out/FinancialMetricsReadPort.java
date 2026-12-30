package com.ecopizza.finance.application.port.out;

import com.ecopizza.catalog.domain.model.Extra;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface FinancialMetricsReadPort {

    List<Order> findOrdersInRange(LocalDateTime start, LocalDateTime end);

    List<OrderItem> findOrderItemsByOrderIds(Collection<Integer> orderIds);

    List<ProductLoss> findProductLossesInRange(LocalDateTime start, LocalDateTime end);

    List<Pizza> findAllPizzas();

    List<Extra> findAllExtras();

    List<Size> findAllSizes();
}
