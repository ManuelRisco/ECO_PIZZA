package com.ecopizza.payments.application.port.in;

import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.payments.application.dto.MercadoPagoChargeResultDTO;
import com.ecopizza.payments.application.dto.MercadoPagoConfigDTO;

public interface PaymentGatewayUseCase {

    boolean isConfigured();

    MercadoPagoConfigDTO obtenerConfiguracionPublica();

    boolean requiresGatewayProcessing(Integer paymentMethodId, CheckoutRequestDTO.PaymentDTO paymentDto);

    MercadoPagoChargeResultDTO procesarPago(Order savedOrder, CheckoutRequestDTO.PaymentDTO paymentDto);
}
