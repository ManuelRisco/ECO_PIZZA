package com.ecopizza.inventory.domain;

import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.inventory.domain.model.StockMovement;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Inventory Domain - Pruebas puras de StockMovement y ProductLoss")
class InventoryDomainTest {

    @Test
    @DisplayName("StockMovement factories respetan signos de entrada/salida y referencias Kardex")
    void stockMovementFactories() {
        StockMovement adj = StockMovement.purchaseOrAdjust(
                StockMovement.MovementType.PURCHASE, "MANUAL_RESTOCK", "Compra harina", 1);
        assertEquals(StockMovement.MovementType.PURCHASE, adj.getMovementType());
        assertEquals("MANUAL_RESTOCK", adj.getReferenceType());

        StockMovement sale = StockMovement.sale(
                StockMovement.ItemType.SIZE, null, null, 2,
                new BigDecimal("-3"), BigDecimal.TEN, new BigDecimal("7"),
                BigDecimal.ZERO, BigDecimal.ZERO, 100, "Venta", 1);
        assertEquals(new BigDecimal("-3"), sale.getQuantity());
        assertEquals("ORDER", sale.getReferenceType());

        StockMovement loss = StockMovement.loss(
                StockMovement.ItemType.INGREDIENT, 5, null, null,
                new BigDecimal("120.00"), new BigDecimal("500.00"), new BigDecimal("380.00"),
                new BigDecimal("0.02"), new BigDecimal("2.40"), 77, null, 2);
        assertEquals(new BigDecimal("-120.00"), loss.getQuantity());
        assertEquals("LOSS", loss.getReferenceType());
        assertEquals("Merma de producto #77", loss.getReason());

        StockMovement ret = StockMovement.stockReturn(
                StockMovement.ItemType.EXTRA, null, 8, null,
                new BigDecimal("2"), new BigDecimal("5"), new BigDecimal("7"),
                new BigDecimal("3.00"), new BigDecimal("6.00"), "ORDER_CANCEL", 100, "Devoluci\u00f3n", 1);
        assertEquals(StockMovement.MovementType.RETURN, ret.getMovementType());
        assertEquals(new BigDecimal("2"), ret.getQuantity());
    }

    @Test
    @DisplayName("ProductLoss aplica reglas de merma manual vs merma de pedido")
    void productLossFactoryAndMetadata() {
        ProductLoss manualLoss = new ProductLoss();
        manualLoss.setItemType(ProductLoss.ItemType.INGREDIENT);
        manualLoss.setCategory(ProductLoss.LossCategory.DAMAGED);
        assertTrue(manualLoss.canRevertManualStock());

        LocalDateTime newDate = LocalDateTime.of(2026, 12, 1, 10, 0);
        manualLoss.updateMetadata("expired", "  Lote vencido  ", newDate);
        assertEquals(ProductLoss.LossCategory.EXPIRED, manualLoss.getCategory());
        assertEquals("Lote vencido", manualLoss.getReason());
        assertEquals(newDate, manualLoss.getLossDate());

        ProductLoss orderLoss = ProductLoss.forCancelledOrderItem(
                55, ProductLoss.ItemType.PIZZA, null, 3, 2,
                "Americana (Grande)", new BigDecimal("2"),
                new BigDecimal("11.50"), null,
                ProductLoss.LossCategory.CANCELLED_ORDER, "Anulaci\u00f3n", 1, newDate);
        assertFalse(orderLoss.canRevertManualStock());
        assertEquals(55, orderLoss.getOrderId());
        assertEquals(new BigDecimal("23.00"), orderLoss.getTotalLossCost());
    }
}
