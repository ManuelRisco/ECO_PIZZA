package com.ecopizza.payments.domain.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Payment {

    private Integer id;
    private Integer orderId;
    private BigDecimal amount;
    private Integer paymentMethodId;
    private PaymentStatus status;
    private String transactionId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public enum PaymentStatus {
        PENDING, PAID, FAILED, REFUNDED
    }

    public Payment() {
    }

    public Payment(Integer id, Integer orderId, BigDecimal amount, Integer paymentMethodId,
                   PaymentStatus status, String transactionId,
                   LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.orderId = orderId;
        this.amount = amount;
        this.paymentMethodId = paymentMethodId;
        this.status = status;
        this.transactionId = transactionId;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void updateDetails(PaymentStatus newStatus, BigDecimal newAmount,
                              String newTransactionId, Integer newPaymentMethodId) {
        this.status = newStatus;
        this.amount = newAmount;
        this.transactionId = newTransactionId;
        this.paymentMethodId = newPaymentMethodId;
        this.updatedAt = LocalDateTime.now();
    }

    public void markPaid() {
        this.status = PaymentStatus.PAID;
        this.updatedAt = LocalDateTime.now();
    }

    public void markFailed() {
        this.status = PaymentStatus.FAILED;
        this.updatedAt = LocalDateTime.now();
    }

    public void markRefunded() {
        this.status = PaymentStatus.REFUNDED;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean belongsToOrder(Integer targetOrderId) {
        return targetOrderId != null && targetOrderId.equals(this.orderId);
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public Integer getOrderId() { return orderId; }
    public void setOrderId(Integer orderId) { this.orderId = orderId; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public Integer getPaymentMethodId() { return paymentMethodId; }
    public void setPaymentMethodId(Integer paymentMethodId) { this.paymentMethodId = paymentMethodId; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }
    public String getTransactionId() { return transactionId; }
    public void setTransactionId(String transactionId) { this.transactionId = transactionId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
