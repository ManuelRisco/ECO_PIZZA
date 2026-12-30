package com.ecopizza.ordering.domain;

import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.model.OrderItem;
import com.ecopizza.ordering.domain.model.Review;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Ordering Domain - Pruebas puras de agregados y entidades DDD")
class OrderDomainTest {

    @Test
    @DisplayName("Order calcula totales con piso cero, verifica pertenencia y transiciona estados")
    void orderTotalsOwnershipAndStateTransitions() {
        Order order = new Order();
        order.setUserId(42);
        order.setStatus(Order.OrderStatus.PENDING);
        order.setStockSettled("DEDUCTED");
        order.setWantsBoleta(true);

        assertTrue(order.belongsTo(42));
        assertFalse(order.belongsTo(99));
        assertTrue(order.isStockDeducted());

        order.applyTotals(new BigDecimal("40.00"), new BigDecimal("5.00"), new BigDecimal("60.00"));
        assertEquals(BigDecimal.ZERO, order.getTotal());

        order.applyTotals(new BigDecimal("50.00"), new BigDecimal("5.00"), new BigDecimal("10.00"));
        assertEquals(new BigDecimal("45.00"), order.getTotal());

        Order.OrderStatus prev = order.transitionTo(Order.OrderStatus.CANCELLED);
        assertEquals(Order.OrderStatus.PENDING, prev);
        assertEquals(Order.OrderStatus.CANCELLED, order.getStatus());
        assertEquals("ANULADA_SIN_EMISION", order.getBoletaEstado());

        order.markStockReturned();
        assertFalse(order.isStockDeducted());
        assertEquals("RETURNED", order.getStockSettled());

        order.markStockLossRecorded();
        assertEquals("LOSS_RECORDED", order.getStockSettled());
    }

    @Test
    @DisplayName("Order detecta emisi\u00f3n de boleta y necesidad de Nota de Cr\u00e9dito al cancelar")
    void orderCreditNoteEligibilityAndMerge() {
        Order order = new Order();
        order.setStatus(Order.OrderStatus.CONFIRMED);
        order.setBoletaSerie("BBB1");
        order.setBoletaNumero(15);
        order.setBoletaEstado("EMITIDA");

        assertTrue(order.hasIssuedReceipt());
        assertFalse(order.hasIssuedCreditNote());
        assertFalse(order.requiresCreditNoteOnCancellation());

        order.transitionTo(Order.OrderStatus.CANCELLED);
        assertTrue(order.requiresCreditNoteOnCancellation());

        Order partial = new Order();
        partial.setNcSerie("BBB1");
        partial.setNcNumero(4);
        partial.setNcEstado("EMITIDA");
        partial.setNotes("Anulado por cliente");
        order.mergeUpdatesFrom(partial);

        assertTrue(order.hasIssuedCreditNote());
        assertFalse(order.requiresCreditNoteOnCancellation());
        assertEquals("Anulado por cliente", order.getNotes());
    }

    @Test
    @DisplayName("OrderItem identifica tipo y calcula precios unitarios y de l\u00ednea")
    void orderItemBehavior() {
        OrderItem pizzaItem = new OrderItem();
        pizzaItem.setItemType("PIZZA");
        pizzaItem.setPizzaId(1);
        pizzaItem.applyPricing(new BigDecimal("30.00"), new BigDecimal("5.00"), 3);

        assertTrue(pizzaItem.isPizza());
        assertFalse(pizzaItem.isExtra());
        assertEquals(new BigDecimal("35.00"), pizzaItem.getUnitPrice());
        assertEquals(new BigDecimal("105.00"), pizzaItem.getLineTotal());

        OrderItem extraItem = new OrderItem();
        extraItem.setItemType("EXTRA");
        extraItem.setExtraId(9);
        assertTrue(extraItem.isExtra());
        assertFalse(extraItem.isPizza());
    }

    @Test
    @DisplayName("Review valida autor\u00eda, actualizaci\u00f3n de contenido y ciclos de activaci\u00f3n/borrado l\u00f3gico")
    void reviewLifecycle() {
        Review review = new Review();
        review.setUserId(15);
        review.setRating(4);
        review.setComment("Buena masa");
        review.activate();

        assertTrue(review.belongsTo(15));
        assertTrue(Boolean.TRUE.equals(review.getActive()));

        review.updateContent(5, "Excelente");
        assertEquals(5, review.getRating());
        assertEquals("Excelente", review.getComment());

        review.deactivate();
        assertFalse(Boolean.TRUE.equals(review.getActive()));

        review.softDelete();
        assertFalse(Boolean.TRUE.equals(review.getActive()));
        assertNotNull(review.getDeletedAt());
    }
}
