package com.ecopizza.inventory.application.port.out;

import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.domain.model.OrderItemExtra;

import java.util.List;
import java.util.Optional;

public interface InventoryOrderPort {

    Optional<Order> findOrderById(Integer orderId);

    Order saveOrder(Order order);

    List<Order> findRecentActiveNonCancelledOrders();

    List<OrderItem> findOrderItems(Integer orderId);

    List<OrderItemExtra> findOrderItemExtras(Integer orderItemId);

    void markOrderPaymentFailed(Integer orderId);
}
