package com.ecopizza.inventory.infrastructure.out.acl;

import com.ecopizza.inventory.application.port.out.InventoryOrderPort;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.domain.model.OrderItemExtra;
import com.ecopizza.ordering.domain.port.out.OrderItemExtraRepositoryPort;
import com.ecopizza.ordering.domain.port.out.OrderItemRepositoryPort;
import com.ecopizza.ordering.domain.port.out.OrderRepositoryPort;
import com.ecopizza.payments.application.port.in.PaymentManagementUseCase;
import com.ecopizza.payments.domain.model.Payment;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class InventoryOrderAclAdapter implements InventoryOrderPort {

    private final OrderRepositoryPort orderRepositoryPort;
    private final OrderItemRepositoryPort orderItemRepositoryPort;
    private final OrderItemExtraRepositoryPort orderItemExtraRepositoryPort;
    private final PaymentManagementUseCase paymentManagementUseCase;

    public InventoryOrderAclAdapter(OrderRepositoryPort orderRepositoryPort,
                                    OrderItemRepositoryPort orderItemRepositoryPort,
                                    OrderItemExtraRepositoryPort orderItemExtraRepositoryPort,
                                    PaymentManagementUseCase paymentManagementUseCase) {
        this.orderRepositoryPort = orderRepositoryPort;
        this.orderItemRepositoryPort = orderItemRepositoryPort;
        this.orderItemExtraRepositoryPort = orderItemExtraRepositoryPort;
        this.paymentManagementUseCase = paymentManagementUseCase;
    }

    @Override
    public Optional<Order> findOrderById(Integer orderId) {
        return orderRepositoryPort.findById(orderId);
    }

    @Override
    public Order saveOrder(Order order) {
        return orderRepositoryPort.save(order);
    }

    @Override
    public List<Order> findRecentActiveNonCancelledOrders() {
        return orderRepositoryPort.findTop150ByStatusNotOrderByCreatedAtDesc(Order.OrderStatus.CANCELLED);
    }

    @Override
    public List<OrderItem> findOrderItems(Integer orderId) {
        return orderItemRepositoryPort.findByOrderId(orderId);
    }

    @Override
    public List<OrderItemExtra> findOrderItemExtras(Integer orderItemId) {
        return orderItemExtraRepositoryPort.findByOrderItemId(orderItemId);
    }

    @Override
    public void markOrderPaymentFailed(Integer orderId) {
        paymentManagementUseCase.updateStatusByOrderIdIfPresent(orderId, Payment.PaymentStatus.FAILED);
    }
}
