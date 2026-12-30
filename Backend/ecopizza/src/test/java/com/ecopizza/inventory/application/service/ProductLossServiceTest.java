package com.ecopizza.inventory.application.service;

import com.ecopizza.inventory.application.dto.OrderLossCandidateDTO;
import com.ecopizza.inventory.application.dto.OrderLossCreateDTO;
import com.ecopizza.inventory.application.dto.ProductLossCreateDTO;
import com.ecopizza.inventory.application.dto.ProductLossDTO;
import com.ecopizza.inventory.application.port.in.OrderStockUseCase;
import com.ecopizza.inventory.application.port.in.ProductLossCommandUseCase;
import com.ecopizza.inventory.application.port.in.ProductLossQueryUseCase;
import com.ecopizza.inventory.application.port.out.InventoryCatalogPort;
import com.ecopizza.inventory.application.port.out.InventoryOrderPort;
import com.ecopizza.inventory.application.port.out.InventoryUserLookupPort;
import com.ecopizza.inventory.application.usecase.loss.ManageDirectLossHandler;
import com.ecopizza.inventory.application.usecase.loss.ManageOrderLossHandler;
import com.ecopizza.inventory.application.usecase.loss.ProductLossCoordinator;
import com.ecopizza.inventory.application.usecase.loss.QueryProductLossUseCaseImpl;
import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.inventory.domain.model.StockMovement;
import com.ecopizza.inventory.domain.port.out.ProductLossRepositoryPort;
import com.ecopizza.inventory.domain.port.out.StockMovementRepositoryPort;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.shared.DirectTransactionPort;
import com.ecopizza.shared.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Tests Unitarios: ProductLoss Query & Command")
class ProductLossServiceTest {

    @Mock
    private ProductLossRepositoryPort productLossRepositoryPort;
    @Mock
    private InventoryCatalogPort catalogPort;
    @Mock
    private InventoryOrderPort orderPort;
    @Mock
    private InventoryUserLookupPort userLookupPort;
    @Mock
    private StockMovementRepositoryPort stockMovementRepositoryPort;
    @Mock
    private OrderStockUseCase orderStockUseCase;

    private ProductLossQueryUseCase queryUseCase;
    private ProductLossCommandUseCase commandUseCase;

    private InventoryCatalogPort.IngredientStock ingredient;

    @BeforeEach
    void setUp() {
        DirectTransactionPort tx = new DirectTransactionPort();
        QueryProductLossUseCaseImpl queryImpl = new QueryProductLossUseCaseImpl(
                productLossRepositoryPort, catalogPort, orderPort, userLookupPort, tx);
        ManageDirectLossHandler directHandler = new ManageDirectLossHandler(
                productLossRepositoryPort, catalogPort, stockMovementRepositoryPort,
                orderStockUseCase, queryImpl, tx);
        ManageOrderLossHandler orderHandler = new ManageOrderLossHandler(
                productLossRepositoryPort, catalogPort, orderPort, stockMovementRepositoryPort,
                orderStockUseCase, queryImpl, tx, null, null);

        queryUseCase = queryImpl;
        commandUseCase = new ProductLossCoordinator(directHandler, orderHandler);

        ingredient = new InventoryCatalogPort.IngredientStock(
                1, "Tomate", "g", new BigDecimal("500.00"), BigDecimal.ZERO,
                new BigDecimal("0.02"), new BigDecimal("50.00"), true);
    }

    @Test
    @DisplayName("Debe registrar merma de un ingrediente y descontar stock registrando movimiento LOSS")
    void testRegistrarMermaIngrediente() {
        when(catalogPort.findIngredientById(1)).thenReturn(Optional.of(ingredient));
        when(productLossRepositoryPort.save(any(ProductLoss.class))).thenAnswer(invocation -> {
            ProductLoss pl = invocation.getArgument(0);
            pl.setId(100);
            return pl;
        });

        ProductLossCreateDTO dto = new ProductLossCreateDTO();
        dto.setItemType("INGREDIENT");
        dto.setIngredientId(1);
        dto.setQuantity(new BigDecimal("100.00"));
        dto.setCategory("EXPIRED");
        dto.setReason("Lote vencido");

        ProductLossDTO result = commandUseCase.createLoss(dto, 1);

        assertNotNull(result);
        assertEquals(100, result.getId());
        assertEquals(new BigDecimal("100.00"), result.getQuantity());
        assertEquals(new BigDecimal("2.00"), result.getTotalLossCost());

        verify(catalogPort).updateIngredientStock(eq(1), eq(new BigDecimal("400.00")), isNull(), isNull());
        verify(stockMovementRepositoryPort).save(any(StockMovement.class));
        verify(orderStockUseCase).evictCatalogCaches();
    }

    @Test
    @DisplayName("Debe calcular resumen de p\u00e9rdidas por categor\u00eda y costos totales")
    void testGetLossSummary() {
        ProductLoss pl1 = new ProductLoss();
        pl1.setId(1);
        pl1.setTotalLossCost(new BigDecimal("10.00"));
        pl1.setQuantity(new BigDecimal("2.00"));
        pl1.setCategory(ProductLoss.LossCategory.DAMAGED);
        pl1.setLossDate(LocalDateTime.now());

        ProductLoss pl2 = new ProductLoss();
        pl2.setId(2);
        pl2.setTotalLossCost(new BigDecimal("15.00"));
        pl2.setQuantity(new BigDecimal("3.00"));
        pl2.setCategory(ProductLoss.LossCategory.EXPIRED);
        pl2.setLossDate(LocalDateTime.now());

        when(productLossRepositoryPort.findByLossDateBetweenOrderByLossDateDesc(any(), any()))
                .thenReturn(List.of(pl1, pl2));

        Map<String, Object> summary = queryUseCase.getLossesSummary(LocalDate.now().minusDays(1), LocalDate.now());

        assertNotNull(summary);
        assertEquals(new BigDecimal("25.00"), summary.get("totalLossCost"));
        assertEquals(2, summary.get("totalCount"));
    }

    @Test
    @DisplayName("Debe jalar un pedido, anularlo y registrar p\u00e9rdidas parciales devolviendo stock de productos no perdidos")
    void testCreateLossesFromOrderCancelsOrderAndRestoresUnselectedItems() {
        Order order = new Order();
        order.setId(42);
        order.setUserId(5);
        order.setStatus(Order.OrderStatus.PREPARING);
        order.setStockSettled("DEDUCTED");
        order.setTotal(new BigDecimal("60.00"));

        OrderItem pizzaItem = new OrderItem();
        pizzaItem.setId(101);
        pizzaItem.setOrderId(42);
        pizzaItem.setItemType("PIZZA");
        pizzaItem.setPizzaId(10);
        pizzaItem.setSizeId(2);
        pizzaItem.setQuantity(1);
        pizzaItem.setUnitCost(new BigDecimal("18.50"));
        pizzaItem.setLineCost(new BigDecimal("18.50"));

        OrderItem sodaItem = new OrderItem();
        sodaItem.setId(102);
        sodaItem.setOrderId(42);
        sodaItem.setItemType("EXTRA");
        sodaItem.setExtraId(20);
        sodaItem.setQuantity(2);
        sodaItem.setUnitCost(new BigDecimal("3.00"));
        sodaItem.setLineCost(new BigDecimal("6.00"));

        InventoryCatalogPort.PizzaSnapshot pizza =
                new InventoryCatalogPort.PizzaSnapshot(10, "Pepperoni", true, false);
        InventoryCatalogPort.SizeStock size =
                new InventoryCatalogPort.SizeStock(2, "Familiar", 10, 2, BigDecimal.ONE);
        InventoryCatalogPort.ExtraStock soda =
                new InventoryCatalogPort.ExtraStock(20, "Coca-Cola 1.5L", 8, 2, new BigDecimal("3.00"), true, false);

        when(orderPort.findOrderById(42)).thenReturn(Optional.of(order));
        when(productLossRepositoryPort.findByOrderId(42)).thenReturn(List.of());
        when(orderPort.findOrderItems(42)).thenReturn(List.of(pizzaItem, sodaItem));
        when(orderPort.findOrderItemExtras(101)).thenReturn(List.of());
        when(catalogPort.findPizzaById(10)).thenReturn(Optional.of(pizza));
        when(catalogPort.findSizeById(2)).thenReturn(Optional.of(size));
        when(catalogPort.findExtraById(20)).thenReturn(Optional.of(soda));
        when(orderPort.saveOrder(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        AtomicInteger seq = new AtomicInteger(500);
        when(productLossRepositoryPort.save(any(ProductLoss.class))).thenAnswer(inv -> {
            ProductLoss pl = inv.getArgument(0);
            pl.setId(seq.incrementAndGet());
            return pl;
        });

        OrderLossCreateDTO req = new OrderLossCreateDTO();
        req.setOrderId(42);
        req.setCategory("CANCELLED_ORDER");
        req.setReason("Cliente cancel\u00f3 cuando la pizza ya estaba horneada");
        req.setRestoreUnselectedStock(true);
        req.setItems(List.of(new OrderLossCreateDTO.OrderLossItemDTO(101, 1)));

        List<ProductLossDTO> created = commandUseCase.createLossesFromOrder(req, 1);

        assertEquals(1, created.size());
        assertEquals(42, created.get(0).getOrderId());
        assertEquals("Pepperoni (Familiar)", created.get(0).getItemName());
        assertEquals(new BigDecimal("18.50"), created.get(0).getTotalLossCost());

        assertEquals(Order.OrderStatus.CANCELLED, order.getStatus());
        assertEquals("LOSS_RECORDED", order.getStockSettled());
        verify(orderPort).saveOrder(order);
        verify(orderPort).markOrderPaymentFailed(42);

        verify(catalogPort).updateExtraStock(eq(20), eq(10), isNull(), isNull());
        verify(stockMovementRepositoryPort).save(any(StockMovement.class));
        verify(orderStockUseCase).evictCatalogCaches();
    }

    @Test
    @DisplayName("Debe rechazar el registro de p\u00e9rdida desde pedido si ya se encuentra anulado")
    void testCreateLossesFromOrderRejectsAlreadyCancelledOrder() {
        Order cancelled = new Order();
        cancelled.setId(55);
        cancelled.setStatus(Order.OrderStatus.CANCELLED);

        when(orderPort.findOrderById(55)).thenReturn(Optional.of(cancelled));

        OrderLossCreateDTO req = new OrderLossCreateDTO();
        req.setOrderId(55);

        assertThrows(BadRequestException.class, () -> commandUseCase.createLossesFromOrder(req, 1));
    }

    @Test
    @DisplayName("Debe listar pedidos activos elegibles para jalar con sus productos y costos")
    void testListPullableOrders() {
        Order active = new Order();
        active.setId(70);
        active.setUserId(3);
        active.setStatus(Order.OrderStatus.CONFIRMED);
        active.setDeliveryType(Order.DeliveryType.DELIVERY);
        active.setStockSettled("DEDUCTED");
        active.setTotal(new BigDecimal("49.90"));

        OrderItem item = new OrderItem();
        item.setId(201);
        item.setOrderId(70);
        item.setItemType("EXTRA");
        item.setExtraId(5);
        item.setQuantity(2);
        item.setUnitPrice(new BigDecimal("5.00"));
        item.setLineTotal(new BigDecimal("10.00"));
        item.setUnitCost(new BigDecimal("2.50"));

        InventoryCatalogPort.ExtraStock ext =
                new InventoryCatalogPort.ExtraStock(5, "Agua San Luis 625ml", 20, 5, new BigDecimal("2.50"), true, false);

        when(orderPort.findRecentActiveNonCancelledOrders()).thenReturn(List.of(active));
        when(productLossRepositoryPort.findAll()).thenReturn(List.of());
        when(userLookupPort.findAllCustomerContacts()).thenReturn(
                Map.of(3, new InventoryUserLookupPort.CustomerContact("Mar\u00eda G\u00f3mez", "maria@correo.com")));
        when(catalogPort.findAllPizzas()).thenReturn(List.of());
        when(catalogPort.findAllExtras()).thenReturn(List.of(ext));
        when(catalogPort.findAllSizes()).thenReturn(List.of());
        when(orderPort.findOrderItems(70)).thenReturn(List.of(item));

        List<OrderLossCandidateDTO> result = queryUseCase.listPullableOrders();

        assertEquals(1, result.size());
        assertEquals(70, result.get(0).getOrderId());
        assertEquals("Mar\u00eda G\u00f3mez", result.get(0).getCustomerName());
        assertEquals(1, result.get(0).getItems().size());
        assertEquals("Agua San Luis 625ml", result.get(0).getItems().get(0).getItemName());
        assertEquals(new BigDecimal("5.00"), result.get(0).getItems().get(0).getLineCost());
    }
}
