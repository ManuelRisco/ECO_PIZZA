package com.ecopizza.ordering.application.usecase.lifecycle;

import com.ecopizza.billing.application.port.in.ElectronicBillingUseCase;
import com.ecopizza.notifications.application.dto.OrderEmailDispatchResultDTO;
import com.ecopizza.notifications.application.port.in.OrderNotificationUseCase;
import com.ecopizza.notifications.application.port.in.StockAlertNotificationUseCase;
import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.application.dto.OrderDTO;
import com.ecopizza.ordering.application.port.in.ChangeOrderStatusUseCase;
import com.ecopizza.ordering.application.port.in.CheckoutOrderUseCase;
import com.ecopizza.ordering.application.port.in.CreateDirectOrderUseCase;
import com.ecopizza.ordering.application.port.in.OrderManagementUseCase;
import com.ecopizza.ordering.application.port.out.OrderingDeliveryFeePort;
import com.ecopizza.ordering.application.port.out.OrderingPromotionPort;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

public class OrderLifecycleCoordinator implements CreateDirectOrderUseCase, ChangeOrderStatusUseCase {

    private final OrderManagementUseCase orderManagementUseCase;
    private final CheckoutOrderUseCase checkoutOrderUseCase;
    private final OrderStatusTransitionHandler statusTransitionHandler;
    private final OrderingPromotionPort promotionPort;
    private final OrderingDeliveryFeePort deliveryFeePort;
    private final OrderNotificationUseCase orderNotificationUseCase;
    private final StockAlertNotificationUseCase stockAlertNotificationUseCase;
    private final ElectronicBillingUseCase electronicBillingUseCase;
    private final TransactionPort transactionPort;

    public OrderLifecycleCoordinator(OrderManagementUseCase orderManagementUseCase,
                                     CheckoutOrderUseCase checkoutOrderUseCase,
                                     OrderStatusTransitionHandler statusTransitionHandler,
                                     OrderingPromotionPort promotionPort,
                                     OrderingDeliveryFeePort deliveryFeePort,
                                     OrderNotificationUseCase orderNotificationUseCase,
                                     StockAlertNotificationUseCase stockAlertNotificationUseCase,
                                     ElectronicBillingUseCase electronicBillingUseCase,
                                     TransactionPort transactionPort) {
        this.orderManagementUseCase = orderManagementUseCase;
        this.checkoutOrderUseCase = checkoutOrderUseCase;
        this.statusTransitionHandler = statusTransitionHandler;
        this.promotionPort = promotionPort;
        this.deliveryFeePort = deliveryFeePort;
        this.orderNotificationUseCase = orderNotificationUseCase;
        this.stockAlertNotificationUseCase = stockAlertNotificationUseCase;
        this.electronicBillingUseCase = electronicBillingUseCase;
        this.transactionPort = transactionPort;
    }

    @Override
    public OrderDTO checkoutAndNotify(CheckoutRequestDTO req) {
        Order orderCreado = checkoutOrderUseCase.checkout(req);
        return buildOrderDtoWithEmailDispatch(orderCreado);
    }

    @Override
    public OrderDTO createDirectOrder(OrderDTO orderDTO, Integer currentUserId, boolean isAdmin) {
        if (!isAdmin || orderDTO.getUserId() == null) {
            orderDTO.setUserId(currentUserId);
        }

        Order.DeliveryType deliveryType = Order.DeliveryType.DELIVERY;
        if (orderDTO.getDeliveryType() != null) {
            deliveryType = Order.DeliveryType.valueOf(orderDTO.getDeliveryType().toUpperCase());
        }

        if (deliveryType == Order.DeliveryType.DELIVERY && orderDTO.getAddressId() == null) {
            throw new IllegalArgumentException("La direcci\u00f3n es requerida para entregas a domicilio");
        }

        Order.DeliveryType finalDeliveryType = deliveryType;
        Order orderCreado = transactionPort.executeInTransaction(() -> {
            BigDecimal deliveryFee;
            if (finalDeliveryType == Order.DeliveryType.PICKUP) {
                deliveryFee = BigDecimal.ZERO;
            } else if (deliveryFeePort != null) {
                deliveryFee = deliveryFeePort.getDeliveryFee();
            } else {
                deliveryFee = orderDTO.getDeliveryFee() != null ? orderDTO.getDeliveryFee() : BigDecimal.ZERO;
            }

            Optional<OrderingPromotionPort.AppliedPromotionSnapshot> promoApplied = promotionPort != null
                    ? promotionPort.tryApplyForDirectOrder(orderDTO.getPromoCode(), orderDTO.getUserId(), orderDTO.getSubtotal())
                    : Optional.empty();
            BigDecimal discount = promoApplied.map(OrderingPromotionPort.AppliedPromotionSnapshot::discount).orElse(BigDecimal.ZERO);
            String promoCode = promoApplied.map(OrderingPromotionPort.AppliedPromotionSnapshot::code).orElse(null);
            Integer promotionId = promoApplied.map(OrderingPromotionPort.AppliedPromotionSnapshot::id).orElse(null);

            Order order = new Order();
            order.setUserId(orderDTO.getUserId());
            order.setAddressId(orderDTO.getAddressId());
            order.setStatus(Order.OrderStatus.PENDING);
            order.setDeliveryType(finalDeliveryType);
            order.setPaymentMethodId(orderDTO.getPaymentMethodId());
            order.applyTotals(orderDTO.getSubtotal(), deliveryFee, discount);
            order.setPromoCode(promoCode);
            order.setPromotionId(promotionId);
            order.setNotes(orderDTO.getNotes());
            order.setStockSettled("PENDING");
            order.setEstimatedDelivery(orderDTO.getEstimatedDelivery() != null
                    ? orderDTO.getEstimatedDelivery()
                    : LocalDateTime.now().plusMinutes(45));

            Order created = orderManagementUseCase.crearOrder(order);
            if (promoCode != null && promotionPort != null) {
                promotionPort.incrementUsageSafely(promoCode);
            }
            return created;
        });

        return buildOrderDtoWithEmailDispatch(orderCreado);
    }

    @Override
    public OrderDTO changeOrderStatus(Integer orderId, String newStatusRaw, Integer actorUserId) {
        OrderStatusTransitionHandler.StatusTransitionResult txResult =
                statusTransitionHandler.applyStatusTransition(orderId, newStatusRaw, actorUserId);

        Order orderActualizado = txResult.updatedOrder();
        Order.OrderStatus newStatus = txResult.newStatus();

        if (orderActualizado.requiresCreditNoteOnCancellation() && electronicBillingUseCase != null) {
            try {
                electronicBillingUseCase.emitirNotaCreditoParaPedido(
                        orderActualizado.getId(),
                        "Anulaci\u00f3n de pedido #" + orderActualizado.getId());
                orderActualizado = orderManagementUseCase.obtenerPorId(orderId).orElse(orderActualizado);
                if (orderNotificationUseCase != null) {
                    orderNotificationUseCase.sendNotaCreditoEmailForOrder(orderActualizado.getId());
                }
            } catch (Exception ignored) {
            }
        }

        if (newStatus == Order.OrderStatus.DELIVERED
                && Boolean.TRUE.equals(orderActualizado.getWantsBoleta())
                && !orderActualizado.hasIssuedReceipt()
                && electronicBillingUseCase != null) {
            try {
                electronicBillingUseCase.emitirComprobanteParaPedido(
                        orderActualizado.getId(),
                        orderActualizado.getBoletaTipoComprobante(),
                        orderActualizado.getBoletaClienteDni(),
                        orderActualizado.getBoletaClienteNombre(),
                        orderActualizado.getBoletaClienteDireccion(),
                        Boolean.TRUE);
                orderActualizado = orderManagementUseCase.obtenerPorId(orderId).orElse(orderActualizado);
                if (orderNotificationUseCase != null) {
                    orderNotificationUseCase.sendBoletaEmailForOrder(orderActualizado.getId());
                }
            } catch (Exception ignored) {
            }
        }

        return new OrderDTO(orderActualizado);
    }

    private OrderDTO buildOrderDtoWithEmailDispatch(Order orderCreado) {
        OrderDTO dto = new OrderDTO(orderCreado);
        dto.setEmailSent(false);
        dto.setAdminEmailSent(false);
        if (orderCreado == null || orderCreado.getId() == null) {
            return dto;
        }
        try {
            if (orderNotificationUseCase != null) {
                OrderEmailDispatchResultDTO mailResult = orderNotificationUseCase.sendOrderCreatedEmails(orderCreado.getId());
                dto.setEmailSent(mailResult.customerEmailSent());
                dto.setEmailSentTo(mailResult.customerEmail());
                dto.setAdminEmailSent(mailResult.adminEmailSent());
            }
            if (stockAlertNotificationUseCase != null) {
                stockAlertNotificationUseCase.synchronizeAlertsAsync();
            }
        } catch (Exception ignored) {
        }
        return dto;
    }
}
