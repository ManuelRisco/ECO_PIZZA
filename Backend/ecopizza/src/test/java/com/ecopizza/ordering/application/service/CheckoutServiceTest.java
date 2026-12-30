package com.ecopizza.ordering.application.service;

import com.ecopizza.billing.application.port.in.ElectronicBillingUseCase;
import com.ecopizza.inventory.application.port.in.OrderStockUseCase;
import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.application.dto.OrderDTO;
import com.ecopizza.ordering.application.port.in.OrderItemExtraManagementUseCase;
import com.ecopizza.ordering.application.port.in.OrderItemManagementUseCase;
import com.ecopizza.ordering.application.port.in.OrderManagementUseCase;
import com.ecopizza.ordering.application.port.out.OrderingAddressPort;
import com.ecopizza.ordering.application.port.out.OrderingCatalogPricingPort;
import com.ecopizza.ordering.application.port.out.OrderingDeliveryFeePort;
import com.ecopizza.ordering.application.port.out.OrderingPaymentPort;
import com.ecopizza.ordering.application.port.out.OrderingPromotionPort;
import com.ecopizza.ordering.application.usecase.checkout.CheckoutOrderService;
import com.ecopizza.ordering.domain.event.OrderPlacedEvent;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.payments.application.port.in.PaymentGatewayUseCase;
import com.ecopizza.shared.DirectTransactionPort;
import com.ecopizza.shared.domain.port.out.DomainEventPublisherPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("CU07: Agregar al Carrito y Checkout - Pruebas TDD")
public class CheckoutServiceTest {

    @Mock
    private OrderManagementUseCase orderManagementUseCase;
    @Mock
    private OrderItemManagementUseCase orderItemManagementUseCase;
    @Mock
    private OrderItemExtraManagementUseCase orderItemExtraManagementUseCase;
    @Mock
    private OrderingAddressPort addressPort;
    @Mock
    private OrderingCatalogPricingPort catalogPricingPort;
    @Mock
    private OrderingPaymentPort paymentPort;
    @Mock
    private OrderingPromotionPort promotionPort;
    @Mock
    private OrderingDeliveryFeePort deliveryFeePort;
    @Mock
    private OrderStockUseCase inventoryService;
    @Mock
    private ElectronicBillingUseCase electronicBillingUseCase;
    @Mock
    private PaymentGatewayUseCase paymentGatewayUseCase;
    @Mock
    private DomainEventPublisherPort domainEventPublisherPort;

    private CheckoutOrderService checkoutService;
    private CheckoutRequestDTO request;

    @BeforeEach
    void setUp() {
        checkoutService = new CheckoutOrderService(
                orderManagementUseCase,
                orderItemManagementUseCase,
                orderItemExtraManagementUseCase,
                addressPort,
                catalogPricingPort,
                paymentPort,
                promotionPort,
                deliveryFeePort,
                inventoryService,
                electronicBillingUseCase,
                paymentGatewayUseCase,
                domainEventPublisherPort,
                new DirectTransactionPort());

        lenient().when(deliveryFeePort.getDeliveryFee()).thenReturn(new BigDecimal("5.00"));
        lenient().when(promotionPort.previewDiscount(any(), any())).thenReturn(Optional.empty());

        request = new CheckoutRequestDTO();

        OrderDTO orderDTO = new OrderDTO();
        orderDTO.setUserId(1);
        orderDTO.setDeliveryType("DELIVERY");
        orderDTO.setSubtotal(new BigDecimal("50.00"));
        orderDTO.setDeliveryFee(new BigDecimal("5.00"));
        request.setOrder(orderDTO);

        CheckoutRequestDTO.AddressDTO addressDTO = new CheckoutRequestDTO.AddressDTO();
        addressDTO.setLine1("123 Main St");
        addressDTO.setCity("Lima");
        addressDTO.setDistrict("Miraflores");
        request.setAddress(addressDTO);

        CheckoutRequestDTO.PaymentDTO paymentDTO = new CheckoutRequestDTO.PaymentDTO();
        paymentDTO.setPaymentMethodId(1);
        paymentDTO.setAmount(new BigDecimal("55.00"));
        request.setPayment(paymentDTO);

        CheckoutRequestDTO.CheckoutItemDTO itemDTO = new CheckoutRequestDTO.CheckoutItemDTO();
        itemDTO.setItemType("PIZZA");
        itemDTO.setPizzaId(1);
        itemDTO.setSizeId(2);
        itemDTO.setQuantity(2);
        itemDTO.setUnitPrice(new BigDecimal("25.00"));
        itemDTO.setLineTotal(new BigDecimal("50.00"));
        request.setItems(Collections.singletonList(itemDTO));
    }

    @Test
    @DisplayName("CU07 - Flujo Principal: Procesar checkout at\u00f3micamente, descontar stock y congelar costos [RF13, RF14]")
    void testCheckoutSuccess() {
        when(addressPort.resolveOrCreateDeliveryAddress(any(), any(), any())).thenReturn(10);

        Order savedOrder = new Order();
        savedOrder.setId(100);
        savedOrder.setUserId(1);
        savedOrder.setTotal(new BigDecimal("55.00"));
        savedOrder.setDeliveryFee(new BigDecimal("5.00"));
        when(orderManagementUseCase.crearOrder(any(Order.class))).thenReturn(savedOrder);

        when(inventoryService.deductCheckoutStockAndCalculateUnitCosts(any(), eq(100), eq(1)))
                .thenReturn(List.of(new BigDecimal("7.23")));

        OrderItem savedItem = new OrderItem();
        savedItem.setId(1000);
        when(orderItemManagementUseCase.crearOrderItem(any(OrderItem.class))).thenReturn(savedItem);

        when(catalogPricingPort.getPizzaBasePrice(1)).thenReturn(new BigDecimal("20.00"));
        when(catalogPricingPort.getSizeExtraCost(2)).thenReturn(new BigDecimal("5.00"));
        when(orderManagementUseCase.actualizarOrder(eq(100), any(Order.class))).thenReturn(savedOrder);

        Order result = checkoutService.checkout(request);

        assertNotNull(result);
        assertEquals(100, result.getId());
        assertEquals(new BigDecimal("55.00"), result.getTotal());

        ArgumentCaptor<OrderItem> itemCaptor = ArgumentCaptor.forClass(OrderItem.class);
        verify(orderItemManagementUseCase, times(1)).crearOrderItem(itemCaptor.capture());
        assertEquals(new BigDecimal("7.23"), itemCaptor.getValue().getUnitCost());
        assertEquals(new BigDecimal("14.46"), itemCaptor.getValue().getLineCost());

        verify(inventoryService, times(1)).deductCheckoutStockAndCalculateUnitCosts(any(), eq(100), eq(1));
        verify(addressPort, times(1)).resolveOrCreateDeliveryAddress(any(), any(), any());
        verify(orderManagementUseCase, times(1)).crearOrder(any(Order.class));
        verify(paymentPort, times(1)).createPayment(eq(100), eq(new BigDecimal("55.00")), eq(1), eq("PENDING"), isNull());
        verify(domainEventPublisherPort).publish(any(OrderPlacedEvent.class));
    }

    @Test
    @DisplayName("CU07 - A2: Error por cantidad no v\u00e1lida")
    void testCheckoutCantidadInvalida() {
        when(addressPort.resolveOrCreateDeliveryAddress(any(), any(), any())).thenReturn(10);
        request.getItems().get(0).setQuantity(0);

        Order savedOrder = new Order();
        savedOrder.setId(100);
        when(orderManagementUseCase.crearOrder(any(Order.class))).thenReturn(savedOrder);

        Exception exception = assertThrows(IllegalArgumentException.class, () -> checkoutService.checkout(request));

        assertEquals("Cantidad inv\u00e1lida. Debe ser mayor a cero.", exception.getMessage());
    }

    @Test
    @DisplayName("CU07 - A4: Producto sin stock suficiente validado por OrderStockUseCase")
    void testCheckoutSinStock() {
        when(addressPort.resolveOrCreateDeliveryAddress(any(), any(), any())).thenReturn(10);

        Order savedOrder = new Order();
        savedOrder.setId(100);
        when(orderManagementUseCase.crearOrder(any(Order.class))).thenReturn(savedOrder);

        when(inventoryService.deductCheckoutStockAndCalculateUnitCosts(any(), eq(100), eq(1)))
                .thenThrow(new IllegalStateException("Stock insuficiente para la cantidad seleccionada."));

        Exception exception = assertThrows(IllegalStateException.class, () -> checkoutService.checkout(request));

        assertEquals("Stock insuficiente para la cantidad seleccionada.", exception.getMessage());
    }

    @Test
    @DisplayName("Boleta h\u00edbrida: Efectivo (PENDING) difiere emisi\u00f3n SUNAT a PENDIENTE_ENTREGA")
    void testCheckoutCashDefersSunatBoletaUntilDelivery() {
        when(addressPort.resolveOrCreateDeliveryAddress(any(), any(), any())).thenReturn(10);

        Order savedOrder = new Order();
        savedOrder.setId(201);
        savedOrder.setTotal(new BigDecimal("55.00"));
        savedOrder.setDeliveryFee(new BigDecimal("5.00"));
        when(orderManagementUseCase.crearOrder(any(Order.class))).thenReturn(savedOrder);
        when(orderManagementUseCase.actualizarOrder(eq(201), any(Order.class))).thenReturn(savedOrder);
        when(orderManagementUseCase.obtenerPorId(201)).thenReturn(Optional.of(savedOrder));

        when(inventoryService.deductCheckoutStockAndCalculateUnitCosts(any(), eq(201), eq(1)))
                .thenReturn(List.of(new BigDecimal("10.00")));
        when(orderItemManagementUseCase.crearOrderItem(any(OrderItem.class))).thenReturn(new OrderItem());
        when(catalogPricingPort.getPizzaBasePrice(1)).thenReturn(new BigDecimal("20.00"));
        when(catalogPricingPort.getSizeExtraCost(2)).thenReturn(new BigDecimal("5.00"));

        request.getPayment().setStatus("PENDING");
        request.setWantsBoleta(true);
        request.setClienteDni("12345678");
        request.setClienteNombre("JUAN PEREZ");

        checkoutService.checkout(request);

        verify(electronicBillingUseCase, times(1)).registrarSolicitudBoletaPendiente(201, "12345678", "JUAN PEREZ");
        verify(electronicBillingUseCase, never()).emitirBoletaParaPedido(any(), any(), any());
    }

    @Test
    @DisplayName("Boleta h\u00edbrida: Pago adelantado (PAID) emite boleta SUNAT inmediatamente en checkout")
    void testCheckoutPrepaidEmitsSunatBoletaImmediately() {
        when(addressPort.resolveOrCreateDeliveryAddress(any(), any(), any())).thenReturn(10);

        Order savedOrder = new Order();
        savedOrder.setId(202);
        savedOrder.setTotal(new BigDecimal("55.00"));
        savedOrder.setDeliveryFee(new BigDecimal("5.00"));
        when(orderManagementUseCase.crearOrder(any(Order.class))).thenReturn(savedOrder);
        when(orderManagementUseCase.actualizarOrder(eq(202), any(Order.class))).thenReturn(savedOrder);
        when(orderManagementUseCase.obtenerPorId(202)).thenReturn(Optional.of(savedOrder));

        when(inventoryService.deductCheckoutStockAndCalculateUnitCosts(any(), eq(202), eq(1)))
                .thenReturn(List.of(new BigDecimal("10.00")));
        when(orderItemManagementUseCase.crearOrderItem(any(OrderItem.class))).thenReturn(new OrderItem());
        when(catalogPricingPort.getPizzaBasePrice(1)).thenReturn(new BigDecimal("20.00"));
        when(catalogPricingPort.getSizeExtraCost(2)).thenReturn(new BigDecimal("5.00"));

        request.getPayment().setStatus("PAID");
        request.setWantsBoleta(true);
        request.setClienteDni("87654321");
        request.setClienteNombre("MARIA LOPEZ");

        checkoutService.checkout(request);

        verify(electronicBillingUseCase, times(1)).emitirBoletaParaPedido(202, "87654321", "MARIA LOPEZ");
        verify(electronicBillingUseCase, never()).registrarSolicitudBoletaPendiente(any(), any(), any());
    }

    @Test
    @DisplayName("Factura FFF1: Pago adelantado (PAID) emite Factura FFF1 inmediatamente con rucVerified=true")
    void testCheckoutPrepaidEmitsSunatFacturaFFF1() {
        when(addressPort.resolveOrCreateDeliveryAddress(any(), any(), any())).thenReturn(10);

        Order savedOrder = new Order();
        savedOrder.setId(203);
        savedOrder.setTotal(new BigDecimal("55.00"));
        savedOrder.setDeliveryFee(new BigDecimal("5.00"));
        when(orderManagementUseCase.crearOrder(any(Order.class))).thenReturn(savedOrder);
        when(orderManagementUseCase.actualizarOrder(eq(203), any(Order.class))).thenReturn(savedOrder);
        when(orderManagementUseCase.obtenerPorId(203)).thenReturn(Optional.of(savedOrder));

        when(inventoryService.deductCheckoutStockAndCalculateUnitCosts(any(), eq(203), eq(1)))
                .thenReturn(List.of(new BigDecimal("10.00")));
        when(orderItemManagementUseCase.crearOrderItem(any(OrderItem.class))).thenReturn(new OrderItem());
        when(catalogPricingPort.getPizzaBasePrice(1)).thenReturn(new BigDecimal("20.00"));
        when(catalogPricingPort.getSizeExtraCost(2)).thenReturn(new BigDecimal("5.00"));

        request.getPayment().setStatus("PAID");
        request.setWantsBoleta(true);
        request.setTipoComprobante(1);
        request.setClienteRuc("20538225763");
        request.setClienteNombre("ECOPIZZA S.A.C.");
        request.setClienteDireccion("AV. JAVIER PRADO 4200");
        request.setRucVerified(true);

        checkoutService.checkout(request);

        verify(electronicBillingUseCase, times(1)).emitirComprobanteParaPedido(
                203, 1, "20538225763", "ECOPIZZA S.A.C.", "AV. JAVIER PRADO 4200", true);
        verify(electronicBillingUseCase, never()).registrarSolicitudComprobantePendiente(any(), any(), any(), any(), any(), any());
    }
}
