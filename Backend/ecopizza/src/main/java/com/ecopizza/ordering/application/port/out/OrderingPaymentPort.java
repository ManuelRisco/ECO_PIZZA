package com.ecopizza.ordering.application.port.out;

import java.math.BigDecimal;

public interface OrderingPaymentPort {

    void createPayment(Integer orderId, BigDecimal amount, Integer paymentMethodId, String statusName, String transactionId);

    void updatePaymentStatusByOrderId(Integer orderId, String statusName);
}
