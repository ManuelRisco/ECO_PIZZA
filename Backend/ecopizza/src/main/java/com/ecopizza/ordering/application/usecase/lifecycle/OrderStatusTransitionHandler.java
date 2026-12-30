package com.ecopizza.ordering.application.usecase.lifecycle;

import com.ecopizza.inventory.application.port.in.OrderStockUseCase;
import com.ecopizza.inventory.application.port.in.ProductLossCommandUseCase;
import com.ecopizza.ordering.application.port.in.OrderManagementUseCase;
import com.ecopizza.ordering.application.port.out.OrderingPaymentPort;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.ResourceNotFoundException;

public class OrderStatusTransitionHandler {

    public record StatusTransitionResult(
            Order updatedOrder,
            Order.OrderStatus previousStatus,
            Order.OrderStatus newStatus
    ) {}

    private final OrderManagementUseCase orderManagementUseCase;
    private final OrderingPaymentPort orderingPaymentPort;
    private final OrderStockUseCase orderStockUseCase;
    private final ProductLossCommandUseCase productLossCommandUseCase;
    private final TransactionPort transactionPort;

    public OrderStatusTransitionHandler(OrderManagementUseCase orderManagementUseCase,
                                        OrderingPaymentPort orderingPaymentPort,
                                        OrderStockUseCase orderStockUseCase,
                                        ProductLossCommandUseCase productLossCommandUseCase,
                                        TransactionPort transactionPort) {
        this.orderManagementUseCase = orderManagementUseCase;
        this.orderingPaymentPort = orderingPaymentPort;
        this.orderStockUseCase = orderStockUseCase;
        this.productLossCommandUseCase = productLossCommandUseCase;
        this.transactionPort = transactionPort;
    }

    public StatusTransitionResult applyStatusTransition(Integer orderId, String newStatusRaw, Integer actorUserId) {
        if (newStatusRaw == null) {
            throw new BadRequestException("El campo 'status' es requerido");
        }
        return transactionPort.executeInTransaction(() -> {
            Order order = orderManagementUseCase.obtenerPorId(orderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado"));

            Order.OrderStatus previousStatus = order.getStatus();
            Order.OrderStatus newStatus = Order.OrderStatus.valueOf(newStatusRaw.toUpperCase());

            if (newStatus == Order.OrderStatus.CANCELLED
                    && previousStatus != Order.OrderStatus.CANCELLED
                    && order.isStockDeducted()) {
                if (previousStatus == Order.OrderStatus.PENDING || previousStatus == Order.OrderStatus.CONFIRMED) {
                    orderStockUseCase.returnOrderStock(order, actorUserId);
                    order.markStockReturned();
                } else if (previousStatus == Order.OrderStatus.PREPARING || previousStatus == Order.OrderStatus.OUT_FOR_DELIVERY) {
                    productLossCommandUseCase.recordCancelledOrderLoss(order, actorUserId);
                    order.markStockLossRecorded();
                }
            }

            order.transitionTo(newStatus);
            Order orderActualizado = orderManagementUseCase.actualizarOrder(orderId, order);

            if (orderingPaymentPort != null) {
                if (newStatus == Order.OrderStatus.PENDING) {
                    orderingPaymentPort.updatePaymentStatusByOrderId(orderId, "PENDING");
                } else if (newStatus == Order.OrderStatus.CONFIRMED
                        || newStatus == Order.OrderStatus.PREPARING
                        || newStatus == Order.OrderStatus.OUT_FOR_DELIVERY
                        || newStatus == Order.OrderStatus.DELIVERED) {
                    orderingPaymentPort.updatePaymentStatusByOrderId(orderId, "PAID");
                } else if (newStatus == Order.OrderStatus.CANCELLED) {
                    orderingPaymentPort.updatePaymentStatusByOrderId(orderId, "FAILED");
                }
            }

            return new StatusTransitionResult(orderActualizado, previousStatus, newStatus);
        });
    }
}
