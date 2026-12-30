package com.ecopizza.ordering.infrastructure.out.acl;

import com.ecopizza.ordering.application.port.out.OrderingPaymentPort;
import com.ecopizza.payments.application.port.in.PaymentManagementUseCase;
import com.ecopizza.payments.domain.model.Payment;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class OrderingPaymentAclAdapter implements OrderingPaymentPort {

    private final PaymentManagementUseCase paymentService;

    public OrderingPaymentAclAdapter(PaymentManagementUseCase paymentService) {
        this.paymentService = paymentService;
    }

    @Override
    public void createPayment(Integer orderId,
                              BigDecimal amount,
                              Integer paymentMethodId,
                              String statusName,
                              String transactionId) {
        Payment payment = new Payment();
        payment.setOrderId(orderId);
        payment.setAmount(amount);
        payment.setPaymentMethodId(paymentMethodId);
        payment.setStatus(Payment.PaymentStatus.valueOf(statusName.toUpperCase()));
        payment.setTransactionId(transactionId);
        paymentService.crearPayment(payment);
    }

    @Override
    public void updatePaymentStatusByOrderId(Integer orderId, String statusName) {
        if (orderId == null || statusName == null) {
            return;
        }
        paymentService.updateStatusByOrderIdIfPresent(
                orderId, Payment.PaymentStatus.valueOf(statusName.toUpperCase()));
    }
}
