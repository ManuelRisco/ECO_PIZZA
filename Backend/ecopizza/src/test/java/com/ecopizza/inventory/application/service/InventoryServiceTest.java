package com.ecopizza.inventory.application.service;

import com.ecopizza.inventory.application.dto.StockMovementDTO;
import com.ecopizza.inventory.application.dto.StockOperationRequestDTO;
import com.ecopizza.inventory.application.port.in.InventoryAdjustmentUseCase;
import com.ecopizza.inventory.application.port.in.OrderStockUseCase;
import com.ecopizza.inventory.application.port.out.InventoryCatalogPort;
import com.ecopizza.inventory.application.port.out.InventoryOrderPort;
import com.ecopizza.inventory.application.port.out.InventoryUserLookupPort;
import com.ecopizza.inventory.application.usecase.stock.AdjustInventoryStockUseCaseImpl;
import com.ecopizza.inventory.application.usecase.stock.CatalogCacheEvictionSupport;
import com.ecopizza.inventory.application.usecase.stock.DeductOrderStockHandler;
import com.ecopizza.inventory.application.usecase.stock.OrderStockCoordinator;
import com.ecopizza.inventory.application.usecase.stock.QueryInventoryUseCaseImpl;
import com.ecopizza.inventory.application.usecase.stock.RestoreOrderStockHandler;
import com.ecopizza.inventory.domain.model.StockMovement;
import com.ecopizza.inventory.domain.port.out.StockMovementRepositoryPort;
import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.shared.DirectTransactionPort;
import com.ecopizza.shared.domain.port.out.CachePort;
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
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas Unitarias para Inventory y Stock Compartido de Masas")
public class InventoryServiceTest {

    @Mock
    private InventoryCatalogPort catalogPort;
    @Mock
    private InventoryOrderPort orderPort;
    @Mock
    private StockMovementRepositoryPort stockMovementRepositoryPort;
    @Mock
    private InventoryUserLookupPort userLookupPort;
    @Mock
    private CachePort cachePort;
    @Mock
    private DomainEventPublisherPort domainEventPublisherPort;

    private InventoryAdjustmentUseCase adjustmentUseCase;
    private OrderStockUseCase orderStockUseCase;

    private InventoryCatalogPort.SizeStock sizeMediana;
    private InventoryCatalogPort.PizzaSnapshot pizzaPepperoni;

    @BeforeEach
    void setUp() {
        DirectTransactionPort tx = new DirectTransactionPort();
        CatalogCacheEvictionSupport cacheEvictionSupport =
                new CatalogCacheEvictionSupport(cachePort, domainEventPublisherPort);
        QueryInventoryUseCaseImpl queryUseCase = new QueryInventoryUseCaseImpl(
                catalogPort, stockMovementRepositoryPort, userLookupPort, tx);
        DeductOrderStockHandler deductHandler = new DeductOrderStockHandler(
                catalogPort, stockMovementRepositoryPort, cacheEvictionSupport, tx);
        RestoreOrderStockHandler restoreHandler = new RestoreOrderStockHandler(
                catalogPort, orderPort, stockMovementRepositoryPort, cacheEvictionSupport, tx);
        orderStockUseCase = new OrderStockCoordinator(deductHandler, restoreHandler, cacheEvictionSupport);
        adjustmentUseCase = new AdjustInventoryStockUseCaseImpl(
                catalogPort, stockMovementRepositoryPort, queryUseCase, cacheEvictionSupport, tx);

        sizeMediana = new InventoryCatalogPort.SizeStock(2, "Mediana", 40, 10, BigDecimal.ONE);
        pizzaPepperoni = new InventoryCatalogPort.PizzaSnapshot(1, "Pepperoni", true, false);
    }

    @Test
    @DisplayName("Descontar stock de masa compartida y registrar movimiento SIZE SALE en Kardex")
    void testDeductCheckoutStockDoughSize() {
        when(catalogPort.findPizzaById(1)).thenReturn(Optional.of(pizzaPepperoni));
        when(catalogPort.findSizeByIdWithLock(2)).thenReturn(Optional.of(sizeMediana));
        when(catalogPort.findPizzaRecipe(1)).thenReturn(Collections.emptyList());
        when(stockMovementRepositoryPort.save(any(StockMovement.class))).thenAnswer(i -> i.getArgument(0));

        CheckoutRequestDTO.CheckoutItemDTO item = new CheckoutRequestDTO.CheckoutItemDTO();
        item.setItemType("PIZZA");
        item.setPizzaId(1);
        item.setSizeId(2);
        item.setQuantity(3);

        List<BigDecimal> costs = orderStockUseCase.deductCheckoutStockAndCalculateUnitCosts(
                List.of(item), 100, 1);

        assertNotNull(costs);
        assertEquals(1, costs.size());

        verify(catalogPort, times(1)).updateSizeStock(2, 37, null);

        ArgumentCaptor<StockMovement> smCaptor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepositoryPort, atLeastOnce()).save(smCaptor.capture());

        List<StockMovement> savedMovements = smCaptor.getAllValues();
        boolean hasSizeSale = savedMovements.stream().anyMatch(sm -> sm.getItemType() == StockMovement.ItemType.SIZE &&
                Integer.valueOf(2).equals(sm.getSizeId()) &&
                sm.getMovementType() == StockMovement.MovementType.SALE &&
                new BigDecimal("-3").compareTo(sm.getQuantity()) == 0);

        assertTrue(hasSizeSale, "Debe registrarse un movimiento SIZE de tipo SALE con cantidad -3");
    }

    @Test
    @DisplayName("Lanzar error cuando no hay suficiente stock de masa para el tama\u00f1o solicitado")
    void testInsufficientDoughStockThrowsException() {
        InventoryCatalogPort.SizeStock scarceDough =
                new InventoryCatalogPort.SizeStock(2, "Mediana", 2, 10, BigDecimal.ONE);
        when(catalogPort.findPizzaById(1)).thenReturn(Optional.of(pizzaPepperoni));
        when(catalogPort.findSizeByIdWithLock(2)).thenReturn(Optional.of(scarceDough));

        CheckoutRequestDTO.CheckoutItemDTO item = new CheckoutRequestDTO.CheckoutItemDTO();
        item.setItemType("PIZZA");
        item.setPizzaId(1);
        item.setSizeId(2);
        item.setQuantity(5);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> orderStockUseCase.deductCheckoutStockAndCalculateUnitCosts(List.of(item), 100, 1));

        assertTrue(ex.getMessage().contains("Stock insuficiente de masa"));
        verify(catalogPort, never()).updateSizeStock(any(), anyInt(), any());
    }

    @Test
    @DisplayName("Restaurar stock de masa compartida al cancelar pedido antes de preparaci\u00f3n")
    void testReturnOrderStockRestoresDough() {
        Order order = new Order();
        order.setId(200);
        order.setStockSettled("DEDUCTED");

        OrderItem oi = new OrderItem();
        oi.setId(500);
        oi.setOrderId(200);
        oi.setItemType("PIZZA");
        oi.setPizzaId(1);
        oi.setSizeId(2);
        oi.setQuantity(4);

        when(orderPort.findOrderItems(200)).thenReturn(List.of(oi));
        when(catalogPort.findSizeById(2)).thenReturn(Optional.of(sizeMediana));
        when(catalogPort.findPizzaRecipe(1)).thenReturn(Collections.emptyList());
        when(orderPort.findOrderItemExtras(500)).thenReturn(Collections.emptyList());

        orderStockUseCase.returnOrderStock(order, 1);

        verify(catalogPort, times(1)).updateSizeStock(2, 44, null);

        ArgumentCaptor<StockMovement> smCaptor = ArgumentCaptor.forClass(StockMovement.class);
        verify(stockMovementRepositoryPort, atLeastOnce()).save(smCaptor.capture());

        boolean hasSizeReturn = smCaptor.getAllValues().stream()
                .anyMatch(sm -> sm.getItemType() == StockMovement.ItemType.SIZE &&
                        Integer.valueOf(2).equals(sm.getSizeId()) &&
                        sm.getMovementType() == StockMovement.MovementType.RETURN &&
                        new BigDecimal("4").compareTo(sm.getQuantity()) == 0);

        assertTrue(hasSizeReturn, "Debe registrarse un movimiento SIZE de tipo RETURN con cantidad +4");
    }

    @Test
    @DisplayName("Reabastecer stock de masa (SIZE) manualmente")
    void testRestockDoughSize() {
        when(catalogPort.findSizeById(2)).thenReturn(Optional.of(sizeMediana));
        when(stockMovementRepositoryPort.save(any(StockMovement.class))).thenAnswer(i -> i.getArgument(0));

        StockOperationRequestDTO req = new StockOperationRequestDTO();
        req.setItemType("SIZE");
        req.setItemId(2);
        req.setQuantity(new BigDecimal("15"));
        req.setReason("Llegada de masas frescas");

        StockMovementDTO result = adjustmentUseCase.restock(req, 1);

        assertNotNull(result);
        verify(catalogPort, times(1)).updateSizeStock(2, 55, null);
    }
}
