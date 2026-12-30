package com.ecopizza.payments.domain.model;

import java.math.BigDecimal;

public record PaymentGatewayChargeRequest(
        BigDecimal amount,
        String description,
        String token,
        String paymentMethodId,
        int installments,
        String payerEmail,
        String identificationType,
        String identificationNumber,
        String phoneNumber,
        boolean yape,
        String externalReference,
        String idempotencyKey,
        String issuerId,
        Integer orderId
) {
}
