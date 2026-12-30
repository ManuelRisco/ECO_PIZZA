package com.ecopizza.ordering.application.service;

import com.ecopizza.billing.application.port.in.ElectronicBillingUseCase;
import com.ecopizza.inventory.application.port.in.OrderStockUseCase;
import com.ecopizza.inventory.application.port.in.ProductLossCommandUseCase;
import com.ecopizza.notifications.application.dto.OrderEmailDispatchResultDTO;
import com.ecopizza.notifications.application.port.in.OrderNotificationUseCase;
import com.ecopizza.notifications.application.port.in.StockAlertNotificationUseCase;
import com.ecopizza.ordering.application.dto.OrderDTO;
import com.ecopizza.ordering.application.port.in.CheckoutOrderUseCase;
import com.ecopizza.ordering.application.port.in.OrderManagementUseCase;
import com.ecopizza.ordering.application.port.out.OrderingDeliveryFeePort;
import com.ecopizza.ordering.application.port.out.OrderingPaymentPort;
import com.ecopizza.ordering.application.port.out.OrderingPromotionPort;
import com.ecopizza.ordering.application.usecase.lifecycle.OrderLifecycleCoordinator;
import com.ecopizza.ordering.application.usecase.lifecycle.OrderStatusTransitionHandler;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.shared.DirectTransactionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests Unitarios: OrderStatusTransitionHandler y OrderLifecycleCoordinator")
class OrderLifecycleServiceTest {

    @Mock
    private OrderManagementUseCase orderManagementUseCase;
    @Mock
    private OrderingPaymentPort orderingPaymentPort;
    @Mock
    private OrderStockUseCase orderStockUseCase;
    @Mock
    private ProductLossCommandUseCase productLossCommandUseCase;
    @Mock
    private CheckoutOrderUseCase checkoutOrderUseCase;
    @Mock
    private OrderStatusTransitionHandler statusTransitionHandlerMock;
    @Mock
    private OrderingPromotionPort promotionPort;
    @Mock
    private OrderingDeliveryFeePort deliveryFeePort;
    @Mock
    private OrderNotificationUseCase orderNotificationUseCase;
    @Mock
    private StockAlertNotificationUseCase stockAlertNotificationUseCase;
    @Mock
    private ElectronicBillingUseCase electronicBillingUseCase;

    private OrderStatusTransitionHandler statusTransitionHandler;
    private OrderLifecycleCoordinator orderLifecycleCoordinator;

    @BeforeEach
    void setUp() {
        DirectTransactionPort tx = new DirectTransactionPort();
        statusTransitionHandler = new OrderStatusTransitionHandler(
                orderManagementUseCase, orderingPaymentPort, orderStockUseCase, productLossCommandUseCase, tx);
        orderLifecycleCoordinator = new OrderLifecycleCoordinator(
                orderManagementUseCase, checkoutOrderUseCase, statusTransitionHandlerMock,
                promotionPort, deliveryFeePort, orderNotificationUseCase,
                stockAlertNotificationUseCase, electronicBillingUseCase, tx);
    }

    @Test
    @DisplayName("PENDING -> CANCELLED con stock DEDUCTED devuelve stock, anula boleta pendiente y marca pago FAILED")
    void applyStatusTransitionPendingToCancelledReturnsStock() {
        Order order = new Order();
        order.setId(10);
        order.setStatus(Order.OrderStatus.PENDING);
        order.setStockSettled("DEDUCTED");
        order.setWantsBoleta(true);
        order.setBoletaNumero(null);

        when(orderManagementUseCase.obtenerPorId(10)).thenReturn(Optional.of(order));
        when(orderManagementUseCase.actualizarOrder(eq(10), any(Order.class))).thenAnswer(inv -> inv.getArgument(1));

        OrderStatusTransitionHandler.StatusTransitionResult result =
                statusTransitionHandler.applyStatusTransition(10, "CANCELLED", 99);

        verify(orderStockUseCase).returnOrderStock(order, 99);
        verifyNoInteractions(productLossCommandUseCase);
        assertEquals(Order.OrderStatus.PENDING, result.previousStatus());
        assertEquals(Order.OrderStatus.CANCELLED, result.newStatus());
        assertEquals("RETURNED", result.updatedOrder().getStockSettled());
        assertEquals("ANULADA_SIN_EMISION", result.updatedOrder().getBoletaEstado());
        verify(orderingPaymentPort).updatePaymentStatusByOrderId(10, "FAILED");
    }

    @Test
    @DisplayName("PREPARING -> CANCELLED con stock DEDUCTED registra p\u00e9rdida de pedido")
    void applyStatusTransitionPreparingToCancelledRecordsLoss() {
        Order order = new Order();
        order.setId(15);
        order.setStatus(Order.OrderStatus.PREPARING);
        order.setStockSettled("DEDUCTED");

        when(orderManagementUseCase.obtenerPorId(15)).thenReturn(Optional.of(order));
        when(orderManagementUseCase.actualizarOrder(eq(15), any(Order.class))).thenAnswer(inv -> inv.getArgument(1));
        when(productLossCommandUseCase.recordCancelledOrderLoss(order, 99)).thenReturn(List.of());

        OrderStatusTransitionHandler.StatusTransitionResult result =
                statusTransitionHandler.applyStatusTransition(15, "CANCELLED", 99);

        verify(productLossCommandUseCase).recordCancelledOrderLoss(order, 99);
        verifyNoInteractions(orderStockUseCase);
        assertEquals("LOSS_RECORDED", result.updatedOrder().getStockSettled());
        verify(orderingPaymentPort).updatePaymentStatusByOrderId(15, "FAILED");
    }

    @Test
    @DisplayName("changeOrderStatus a CANCELLED con boleta emitida emite Nota de Cr\u00e9dito y env\u00eda correo fuera de la TX")
    void changeOrderStatusCancelledWithIssuedBoletaEmitsCreditNoteAndEmails() {
        Order cancelledWithBoleta = new Order();
        cancelledWithBoleta.setId(20);
        cancelledWithBoleta.setStatus(Order.OrderStatus.CANCELLED);
        cancelledWithBoleta.setBoletaSerie("BBB1");
        cancelledWithBoleta.setBoletaNumero(5);
        cancelledWithBoleta.setNcNumero(null);

        Order refreshed = new Order();
        refreshed.setId(20);
        refreshed.setStatus(Order.OrderStatus.CANCELLED);
        refreshed.setBoletaSerie("BBB1");
        refreshed.setBoletaNumero(5);
        refreshed.setNcSerie("BBB1");
        refreshed.setNcNumero(12);
        refreshed.setNcEstado("EMITIDA");

        when(statusTransitionHandlerMock.applyStatusTransition(20, "CANCELLED", 1))
                .thenReturn(new OrderStatusTransitionHandler.StatusTransitionResult(
                        cancelledWithBoleta, Order.OrderStatus.CONFIRMED, Order.OrderStatus.CANCELLED));
        when(orderManagementUseCase.obtenerPorId(20)).thenReturn(Optional.of(refreshed));
        when(orderNotificationUseCase.sendNotaCreditoEmailForOrder(20)).thenReturn(true);

        OrderDTO dto = orderLifecycleCoordinator.changeOrderStatus(20, "CANCELLED", 1);

        verify(electronicBillingUseCase).emitirNotaCreditoParaPedido(eq(20), contains("20"));
        verify(orderNotificationUseCase).sendNotaCreditoEmailForOrder(20);
        assertEquals("CANCELLED", dto.getStatus());
        assertEquals("BBB1", dto.getNcSerie());
        assertEquals(12, dto.getNcNumero());
    }

    @Test
    @DisplayName("changeOrderStatus a DELIVERED con boleta pendiente emite comprobante SUNAT y env\u00eda correo")
    void changeOrderStatusDeliveredWithPendingBoletaEmitsReceiptAndEmails() {
        Order deliveredPendingBoleta = new Order();
        deliveredPendingBoleta.setId(30);
        deliveredPendingBoleta.setStatus(Order.OrderStatus.DELIVERED);
        deliveredPendingBoleta.setWantsBoleta(true);
        deliveredPendingBoleta.setBoletaTipoComprobante(3);
        deliveredPendingBoleta.setBoletaClienteDni("12345678");
        deliveredPendingBoleta.setBoletaClienteNombre("Ana Torres");
        deliveredPendingBoleta.setBoletaNumero(null);

        Order refreshed = new Order();
        refreshed.setId(30);
        refreshed.setStatus(Order.OrderStatus.DELIVERED);
        refreshed.setWantsBoleta(true);
        refreshed.setBoletaSerie("B001");
        refreshed.setBoletaNumero(45);
        refreshed.setBoletaEstado("EMITIDA");

        when(statusTransitionHandlerMock.applyStatusTransition(30, "DELIVERED", 1))
                .thenReturn(new OrderStatusTransitionHandler.StatusTransitionResult(
                        deliveredPendingBoleta, Order.OrderStatus.OUT_FOR_DELIVERY, Order.OrderStatus.DELIVERED));
        when(orderManagementUseCase.obtenerPorId(30)).thenReturn(Optional.of(refreshed));
        when(orderNotificationUseCase.sendBoletaEmailForOrder(30)).thenReturn(true);

        OrderDTO dto = orderLifecycleCoordinator.changeOrderStatus(30, "DELIVERED", 1);

        verify(electronicBillingUseCase).emitirComprobanteParaPedido(
                30, 3, "12345678", "Ana Torres", null, Boolean.TRUE);
        verify(orderNotificationUseCase).sendBoletaEmailForOrder(30);
        assertEquals("DELIVERED", dto.getStatus());
        assertEquals("B001", dto.getBoletaSerie());
        assertEquals(45, dto.getBoletaNumero());
    }

    @Test
    @DisplayName("createDirectOrder valida direcci\u00f3n requerida cuando deliveryType es DELIVERY")
    void createDirectOrderRequiresAddressForDelivery() {
        OrderDTO dto = new OrderDTO();
        dto.setDeliveryType("DELIVERY");
        dto.setAddressId(null);
        dto.setSubtotal(new BigDecimal("40.00"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> orderLifecycleCoordinator.createDirectOrder(dto, 5, false));

        assertTrue(ex.getMessage().contains("direcci\u00f3n"));
        verifyNoInteractions(orderManagementUseCase);
    }

    @Test
    @DisplayName("createDirectOrder aplica promoci\u00f3n, tarifa de delivery y metadatos de correo en OrderDTO")
    void createDirectOrderAppliesPromoAndPopulatesEmailMetadata() {
        OrderDTO reqDto = new OrderDTO();
        reqDto.setDeliveryType("DELIVERY");
        reqDto.setAddressId(7);
        reqDto.setPaymentMethodId(1);
        reqDto.setPromoCode("ECO10");
        reqDto.setSubtotal(new BigDecimal("50.00"));

        when(deliveryFeePort.getDeliveryFee()).thenReturn(new BigDecimal("6.00"));
        when(promotionPort.tryApplyForDirectOrder("ECO10", 5, new BigDecimal("50.00")))
                .thenReturn(Optional.of(new OrderingPromotionPort.AppliedPromotionSnapshot(9, "ECO10", new BigDecimal("5.00"))));
        when(orderManagementUseCase.crearOrder(any(Order.class))).thenAnswer(inv -> {
            Order created = inv.getArgument(0);
            created.setId(88);
            return created;
        });
        when(orderNotificationUseCase.sendOrderCreatedEmails(88))
                .thenReturn(new OrderEmailDispatchResultDTO(true, "cliente@test.com", true, 2));

        OrderDTO result = orderLifecycleCoordinator.createDirectOrder(reqDto, 5, false);

        assertEquals(88, result.getId());
        assertEquals(new BigDecimal("6.00"), result.getDeliveryFee());
        assertEquals(new BigDecimal("5.00"), result.getDiscount());
        assertEquals(new BigDecimal("51.00"), result.getTotal());
        assertEquals(Boolean.TRUE, result.getEmailSent());
        assertEquals("cliente@test.com", result.getEmailSentTo());
        assertEquals(Boolean.TRUE, result.getAdminEmailSent());
        verify(promotionPort).incrementUsageSafely("ECO10");
        verify(stockAlertNotificationUseCase).synchronizeAlertsAsync();
    }
}
