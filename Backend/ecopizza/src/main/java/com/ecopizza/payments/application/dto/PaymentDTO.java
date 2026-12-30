package com.ecopizza.payments.application.dto;

import com.ecopizza.payments.domain.model.Payment;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class PaymentDTO {
    private Integer id;
    private Integer orderId;
    private BigDecimal amount;
    private Integer paymentMethodId;
    private String status;
    private String transactionId;
    private LocalDateTime createdAt;

    public PaymentDTO(Payment payment) {
        this.id = payment.getId();
        this.orderId = payment.getOrderId();
        this.amount = payment.getAmount();
        this.paymentMethodId = payment.getPaymentMethodId();
        this.status = payment.getStatus() != null ? payment.getStatus().name() : null;
        this.transactionId = payment.getTransactionId();
        this.createdAt = payment.getCreatedAt();
    }
}
