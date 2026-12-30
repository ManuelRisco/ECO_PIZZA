package com.ecopizza.payments.application.port.out;

import com.ecopizza.payments.application.dto.MercadoPagoChargeResultDTO;
import com.ecopizza.payments.domain.model.PaymentGatewayChargeRequest;

public interface PaymentGatewayClientPort {

    boolean isConfigured();

    String getPublicKey();

    boolean isSandboxMode();

    MercadoPagoChargeResultDTO charge(PaymentGatewayChargeRequest request);
}
