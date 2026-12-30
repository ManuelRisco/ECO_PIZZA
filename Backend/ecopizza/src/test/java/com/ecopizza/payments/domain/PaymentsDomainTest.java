package com.ecopizza.payments.domain;

import com.ecopizza.payments.domain.model.Payment;
import com.ecopizza.payments.domain.model.PaymentMethod;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Payments Domain - Pruebas puras de Payment y PaymentMethod")
class PaymentsDomainTest {

    @Test
    @DisplayName("Payment transiciona estados y valida pertenencia de pedido")
    void paymentLifecycle() {
        Payment payment = new Payment();
        payment.setOrderId(77);
        payment.setStatus(Payment.PaymentStatus.PENDING);

        assertTrue(payment.belongsToOrder(77));
        assertFalse(payment.belongsToOrder(88));

        payment.markPaid();
        assertEquals(Payment.PaymentStatus.PAID, payment.getStatus());

        payment.markRefunded();
        assertEquals(Payment.PaymentStatus.REFUNDED, payment.getStatus());

        payment.markFailed();
        assertEquals(Payment.PaymentStatus.FAILED, payment.getStatus());

        payment.updateDetails(Payment.PaymentStatus.PAID, new BigDecimal("65.00"), "MP-999", 2);
        assertEquals(Payment.PaymentStatus.PAID, payment.getStatus());
        assertEquals(new BigDecimal("65.00"), payment.getAmount());
        assertEquals("MP-999", payment.getTransactionId());
        assertEquals(2, payment.getPaymentMethodId());
    }

    @Test
    @DisplayName("PaymentMethod gestiona soft delete, restauraci\u00f3n y elegibilidad de pasarela")
    void paymentMethodLifecycle() {
        PaymentMethod yape = new PaymentMethod();
        yape.setName("Yape QR");
        assertTrue(yape.isGatewayEligible());
        assertFalse(yape.isDeleted());

        PaymentMethod cash = new PaymentMethod();
        cash.setName("Efectivo contra entrega");
        assertFalse(cash.isGatewayEligible());

        yape.softDelete();
        assertTrue(yape.isDeleted());
        assertFalse(yape.isActive());

        yape.restore();
        assertFalse(yape.isDeleted());
        assertTrue(yape.isActive());

        yape.softDelete();
        yape.changeActiveStatus(true);
        assertFalse(yape.isDeleted());
        assertTrue(yape.isActive());
    }
}
