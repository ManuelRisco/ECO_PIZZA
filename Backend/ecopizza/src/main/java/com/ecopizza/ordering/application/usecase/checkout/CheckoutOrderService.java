package com.ecopizza.ordering.application.usecase.checkout;

import com.ecopizza.billing.application.port.in.ElectronicBillingUseCase;
import com.ecopizza.inventory.application.port.in.OrderStockUseCase;
import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.application.port.in.CheckoutOrderUseCase;
import com.ecopizza.ordering.application.port.in.OrderItemExtraManagementUseCase;
import com.ecopizza.ordering.application.port.in.OrderItemManagementUseCase;
import com.ecopizza.ordering.application.port.in.OrderManagementUseCase;
import com.ecopizza.ordering.application.port.out.OrderingAddressPort;
import com.ecopizza.ordering.application.port.out.OrderingCatalogPricingPort;
import com.ecopizza.ordering.application.port.out.OrderingDeliveryFeePort;
import com.ecopizza.ordering.application.port.out.OrderingPaymentPort;
import com.ecopizza.ordering.application.port.out.OrderingPromotionPort;
import com.ecopizza.ordering.domain.event.OrderPlacedEvent;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.payments.application.dto.MercadoPagoChargeResultDTO;
import com.ecopizza.payments.application.port.in.PaymentGatewayUseCase;
import com.ecopizza.shared.domain.port.out.DomainEventPublisherPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class CheckoutOrderService implements CheckoutOrderUseCase {

    private final OrderManagementUseCase orderManagementUseCase;
    private final OrderingAddressPort addressPort;
    private final OrderingPaymentPort paymentPort;
    private final OrderingPromotionPort promotionPort;
    private final OrderingDeliveryFeePort deliveryFeePort;
    private final OrderStockUseCase orderStockUseCase;
    private final ElectronicBillingUseCase electronicBillingUseCase;
    private final PaymentGatewayUseCase paymentGatewayUseCase;
    private final DomainEventPublisherPort domainEventPublisherPort;
    private final TransactionPort transactionPort;
    private final CheckoutItemPricingHelper itemPricingHelper;

    public CheckoutOrderService(OrderManagementUseCase orderManagementUseCase,
                                OrderItemManagementUseCase orderItemManagementUseCase,
                                OrderItemExtraManagementUseCase orderItemExtraManagementUseCase,
                                OrderingAddressPort addressPort,
                                OrderingCatalogPricingPort catalogPricingPort,
                                OrderingPaymentPort paymentPort,
                                OrderingPromotionPort promotionPort,
                                OrderingDeliveryFeePort deliveryFeePort,
                                OrderStockUseCase orderStockUseCase,
                                ElectronicBillingUseCase electronicBillingUseCase,
                                PaymentGatewayUseCase paymentGatewayUseCase,
                                DomainEventPublisherPort domainEventPublisherPort,
                                TransactionPort transactionPort) {
        this.orderManagementUseCase = orderManagementUseCase;
        this.addressPort = addressPort;
        this.paymentPort = paymentPort;
        this.promotionPort = promotionPort;
        this.deliveryFeePort = deliveryFeePort;
        this.orderStockUseCase = orderStockUseCase;
        this.electronicBillingUseCase = electronicBillingUseCase;
        this.paymentGatewayUseCase = paymentGatewayUseCase;
        this.domainEventPublisherPort = domainEventPublisherPort;
        this.transactionPort = transactionPort;
        this.itemPricingHelper = new CheckoutItemPricingHelper(
                catalogPricingPort, orderItemManagementUseCase, orderItemExtraManagementUseCase);
    }

    @Override
    public Order checkout(CheckoutRequestDTO req) {
        Order savedOrder = transactionPort.executeInTransaction(() -> executeCheckoutTransaction(req));
        if (domainEventPublisherPort != null && savedOrder != null && savedOrder.getId() != null) {
            domainEventPublisherPort.publish(new OrderPlacedEvent(savedOrder.getId(), savedOrder.getUserId()));
        }
        return savedOrder;
    }

    private Order executeCheckoutTransaction(CheckoutRequestDTO req) {
        Integer addressId = resolveAddress(req);

        String promoCode = req.getOrder().getPromoCode();
        Optional<OrderingPromotionPort.AppliedPromotionSnapshot> promoPreview = promotionPort != null
                ? promotionPort.previewDiscount(promoCode, req.getOrder().getSubtotal())
                : Optional.empty();
        BigDecimal initialDiscount = promoPreview
                .map(OrderingPromotionPort.AppliedPromotionSnapshot::discount)
                .orElse(BigDecimal.ZERO);
        Integer promotionId = promoPreview
                .map(OrderingPromotionPort.AppliedPromotionSnapshot::id)
                .orElse(null);

        Order savedOrder = initializeOrder(req, addressId, initialDiscount, promotionId);
        BigDecimal realSubtotal = processItems(req, savedOrder.getId());
        savedOrder = finalizeOrderTotals(savedOrder, req, realSubtotal, promotionId != null ? promoCode : null);

        boolean paid = processPayment(req, savedOrder);

        if (promoPreview.isPresent() && promotionPort != null) {
            promotionPort.incrementUsageSafely(promoPreview.get().code());
        }

        savedOrder = processElectronicReceipt(req, savedOrder, paid);
        return savedOrder;
    }

    private Integer resolveAddress(CheckoutRequestDTO req) {
        if (!"DELIVERY".equalsIgnoreCase(req.getOrder().getDeliveryType())) {
            return null;
        }
        return addressPort.resolveOrCreateDeliveryAddress(
                req.getOrder().getUserId(),
                req.getOrder().getAddressId(),
                req.getAddress());
    }

    private Order initializeOrder(CheckoutRequestDTO req, Integer addressId, BigDecimal discount, Integer promotionId) {
        Order order = new Order();
        order.setUserId(req.getOrder().getUserId());
        order.setAddressId(addressId);
        order.setStatus(Order.OrderStatus.PENDING);
        Order.DeliveryType deliveryType = Order.DeliveryType.valueOf(req.getOrder().getDeliveryType().toUpperCase());
        order.setDeliveryType(deliveryType);
        order.setPaymentMethodId(req.getOrder().getPaymentMethodId());

        BigDecimal resolvedDeliveryFee;
        if (deliveryType == Order.DeliveryType.PICKUP) {
            resolvedDeliveryFee = BigDecimal.ZERO;
        } else if (deliveryFeePort != null) {
            resolvedDeliveryFee = deliveryFeePort.getDeliveryFee();
        } else {
            resolvedDeliveryFee = req.getOrder().getDeliveryFee() != null ? req.getOrder().getDeliveryFee() : BigDecimal.ZERO;
        }

        order.applyTotals(req.getOrder().getSubtotal(), resolvedDeliveryFee, discount);
        order.setPromoCode(req.getOrder().getPromoCode());
        order.setPromotionId(promotionId);
        order.setNotes(req.getOrder().getNotes());
        order.setStockSettled("DEDUCTED");
        order.setEstimatedDelivery(req.getOrder().getEstimatedDelivery() != null
                ? req.getOrder().getEstimatedDelivery()
                : LocalDateTime.now().plusMinutes(45));

        return orderManagementUseCase.crearOrder(order);
    }

    private BigDecimal processItems(CheckoutRequestDTO req, Integer orderId) {
        BigDecimal realSubtotal = BigDecimal.ZERO;
        if (req.getItems() == null) {
            return realSubtotal;
        }

        for (CheckoutRequestDTO.CheckoutItemDTO itemDTO : req.getItems()) {
            if (itemDTO.getQuantity() == null || itemDTO.getQuantity() <= 0) {
                throw new IllegalArgumentException("Cantidad inv\u00e1lida. Debe ser mayor a cero.");
            }
        }

        List<BigDecimal> unitDirectCosts = orderStockUseCase != null
                ? orderStockUseCase.deductCheckoutStockAndCalculateUnitCosts(
                        req.getItems(), orderId, req.getOrder() != null ? req.getOrder().getUserId() : null)
                : Collections.emptyList();

        for (int idx = 0; idx < req.getItems().size(); idx++) {
            CheckoutRequestDTO.CheckoutItemDTO itemDTO = req.getItems().get(idx);
            BigDecimal[] costs = itemPricingHelper.calculateItemCosts(itemDTO);
            BigDecimal totalUnitPrice = costs[0].add(costs[1]).add(costs[2]);
            BigDecimal lineTotal = totalUnitPrice.multiply(BigDecimal.valueOf(itemDTO.getQuantity()));

            BigDecimal directUnitCost = (unitDirectCosts != null && idx < unitDirectCosts.size() && unitDirectCosts.get(idx) != null)
                    ? unitDirectCosts.get(idx)
                    : BigDecimal.ZERO;
            BigDecimal directLineCost = directUnitCost.multiply(BigDecimal.valueOf(itemDTO.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            realSubtotal = realSubtotal.add(lineTotal);
            itemPricingHelper.persistOrderItemAndExtras(
                    orderId, itemDTO, totalUnitPrice, costs[1], lineTotal, directUnitCost, directLineCost);
        }
        return realSubtotal;
    }

    private Order finalizeOrderTotals(Order savedOrder, CheckoutRequestDTO req, BigDecimal realSubtotal, String validPromoCode) {
        BigDecimal discount = BigDecimal.ZERO;
        if (validPromoCode != null && !validPromoCode.trim().isEmpty() && promotionPort != null) {
            discount = promotionPort.applyUserValidatedDiscount(validPromoCode, req.getOrder().getUserId(), realSubtotal);
        }
        savedOrder.applyTotals(realSubtotal, savedOrder.getDeliveryFee(), discount);
        return orderManagementUseCase.actualizarOrder(savedOrder.getId(), savedOrder);
    }

    private boolean processPayment(CheckoutRequestDTO req, Order savedOrder) {
        if (req.getPayment() != null && req.getPayment().getPaymentMethodId() != null) {
            CheckoutRequestDTO.PaymentDTO payReq = req.getPayment();
            String resolvedStatus = payReq.getStatus() != null ? payReq.getStatus().toUpperCase() : "PENDING";
            String resolvedTxId = payReq.getTransactionId();

            if (paymentGatewayUseCase != null
                    && paymentGatewayUseCase.requiresGatewayProcessing(payReq.getPaymentMethodId(), payReq)) {
                MercadoPagoChargeResultDTO mpResult = paymentGatewayUseCase.procesarPago(savedOrder, payReq);
                if (mpResult.processedViaMercadoPago()) {
                    resolvedStatus = "PAID";
                    resolvedTxId = mpResult.transactionId();
                    savedOrder.setStatus(Order.OrderStatus.CONFIRMED);
                    orderManagementUseCase.actualizarOrder(savedOrder.getId(), savedOrder);
                }
            }

            paymentPort.createPayment(
                    savedOrder.getId(),
                    savedOrder.getTotal(),
                    payReq.getPaymentMethodId(),
                    resolvedStatus,
                    resolvedTxId);
            return "PAID".equalsIgnoreCase(resolvedStatus);
        }
        return false;
    }

    private Order processElectronicReceipt(CheckoutRequestDTO req, Order savedOrder, boolean paid) {
        boolean wantsBoleta = Boolean.TRUE.equals(req.getWantsBoleta())
                || (req.getOrder() != null && Boolean.TRUE.equals(req.getOrder().getWantsBoleta()));
        if (!wantsBoleta || electronicBillingUseCase == null) {
            return savedOrder;
        }

        boolean isFactura = Integer.valueOf(1).equals(req.getTipoComprobante())
                || (req.getOrder() != null && Integer.valueOf(1).equals(req.getOrder().getBoletaTipoComprobante()))
                || (req.getClienteRuc() != null && !req.getClienteRuc().isBlank());
        String reqNombre = req.getClienteNombre() != null && !req.getClienteNombre().isBlank()
                ? req.getClienteNombre().trim()
                : (req.getOrder() != null ? req.getOrder().getBoletaClienteNombre() : null);

        if (isFactura) {
            String reqRuc = req.getClienteRuc() != null && !req.getClienteRuc().isBlank()
                    ? req.getClienteRuc().trim()
                    : (req.getClienteDni() != null && !req.getClienteDni().isBlank()
                        ? req.getClienteDni().trim()
                        : (req.getOrder() != null ? req.getOrder().getBoletaClienteDni() : null));
            String reqDireccion = req.getClienteDireccion() != null && !req.getClienteDireccion().isBlank()
                    ? req.getClienteDireccion().trim()
                    : (req.getOrder() != null ? req.getOrder().getBoletaClienteDireccion() : null);
            Boolean rucVerified = Boolean.TRUE.equals(req.getRucVerified());
            if (paid) {
                electronicBillingUseCase.emitirComprobanteParaPedido(
                        savedOrder.getId(), 1, reqRuc, reqNombre, reqDireccion, rucVerified);
            } else {
                electronicBillingUseCase.registrarSolicitudComprobantePendiente(
                        savedOrder.getId(), 1, reqRuc, reqNombre, reqDireccion, rucVerified);
            }
        } else {
            String reqDni = req.getClienteDni() != null && !req.getClienteDni().isBlank()
                    ? req.getClienteDni().trim()
                    : (req.getOrder() != null ? req.getOrder().getBoletaClienteDni() : null);
            if (paid) {
                electronicBillingUseCase.emitirBoletaParaPedido(savedOrder.getId(), reqDni, reqNombre);
            } else {
                electronicBillingUseCase.registrarSolicitudBoletaPendiente(savedOrder.getId(), reqDni, reqNombre);
            }
        }
        return orderManagementUseCase.obtenerPorId(savedOrder.getId()).orElse(savedOrder);
    }
}
