package com.ecopizza.payments.application.usecase.gateway;

import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.payments.application.dto.MercadoPagoChargeResultDTO;
import com.ecopizza.payments.application.dto.MercadoPagoConfigDTO;
import com.ecopizza.payments.application.port.in.PaymentGatewayUseCase;
import com.ecopizza.payments.application.port.in.PaymentMethodManagementUseCase;
import com.ecopizza.payments.application.port.out.PaymentCustomerPort;
import com.ecopizza.payments.application.port.out.PaymentGatewayClientPort;
import com.ecopizza.payments.domain.model.PaymentGatewayChargeRequest;
import com.ecopizza.payments.domain.model.PaymentMethod;
import com.ecopizza.shared.exception.BadRequestException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class ProcessMercadoPagoUseCase implements PaymentGatewayUseCase {

    private final PaymentCustomerPort paymentCustomerPort;
    private final PaymentMethodManagementUseCase paymentMethodManagementUseCase;
    private final PaymentGatewayClientPort paymentGatewayClient;

    public ProcessMercadoPagoUseCase(PaymentCustomerPort paymentCustomerPort,
                                     PaymentMethodManagementUseCase paymentMethodManagementUseCase,
                                     PaymentGatewayClientPort paymentGatewayClient) {
        this.paymentCustomerPort = paymentCustomerPort;
        this.paymentMethodManagementUseCase = paymentMethodManagementUseCase;
        this.paymentGatewayClient = paymentGatewayClient;
    }

    @Override
    public boolean isConfigured() {
        return paymentGatewayClient.isConfigured();
    }

    @Override
    public MercadoPagoConfigDTO obtenerConfiguracionPublica() {
        boolean configured = paymentGatewayClient.isConfigured();
        return new MercadoPagoConfigDTO(
                configured,
                paymentGatewayClient.getPublicKey(),
                paymentGatewayClient.isSandboxMode(),
                "PEN",
                "es-PE",
                List.of("CARD", "YAPE")
        );
    }

    @Override
    public boolean requiresGatewayProcessing(Integer paymentMethodId, CheckoutRequestDTO.PaymentDTO paymentDto) {
        if (!isConfigured() || paymentDto == null) {
            return false;
        }
        if (paymentDto.getMercadoPagoToken() != null && !paymentDto.getMercadoPagoToken().isBlank()) {
            return true;
        }
        if (paymentMethodId != null) {
            return paymentMethodManagementUseCase.obtenerPorId(paymentMethodId)
                    .map(PaymentMethod::isGatewayEligible)
                    .orElse(false);
        }
        return false;
    }

    @Override
    public MercadoPagoChargeResultDTO procesarPago(Order savedOrder, CheckoutRequestDTO.PaymentDTO paymentDto) {
        if (!isConfigured()) {
            return new MercadoPagoChargeResultDTO(
                    false,
                    null,
                    "LOCAL_MODE",
                    "credentials_not_configured",
                    null,
                    paymentDto != null ? paymentDto.getTransactionId() : null,
                    "Mercado Pago sin credenciales en .env; modo local activo."
            );
        }

        if (paymentDto == null || paymentDto.getMercadoPagoToken() == null || paymentDto.getMercadoPagoToken().isBlank()) {
            throw new BadRequestException(
                    "Falta el token seguro de Mercado Pago. Completa el formulario de pago en el m\u00f3dulo de Mercado Pago antes de confirmar.");
        }

        BigDecimal verifiedAmount = savedOrder.getTotal() != null
                ? savedOrder.getTotal().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        if (verifiedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("El monto del pedido debe ser mayor a S/ 0.00 para cobrar en Mercado Pago.");
        }

        PaymentCustomerPort.PayerProfile payer = (savedOrder.getUserId() != null && paymentCustomerPort != null)
                ? paymentCustomerPort.findPayerByUserId(savedOrder.getUserId().longValue()).orElse(null)
                : null;

        String payerEmail = firstNonBlank(
                paymentDto.getMercadoPagoPayerEmail(),
                payer != null ? payer.email() : null,
                "cliente@pizzahut-mvp.pe"
        );
        String mpMethodId = firstNonBlank(paymentDto.getMercadoPagoPaymentMethodId(), "visa").toLowerCase(Locale.ROOT);
        boolean isYape = "yape".equalsIgnoreCase(mpMethodId);

        int installments = isYape
                ? 1
                : (paymentDto.getMercadoPagoInstallments() != null && paymentDto.getMercadoPagoInstallments() > 0
                    ? paymentDto.getMercadoPagoInstallments()
                    : 1);

        String docNumber = firstNonBlank(
                paymentDto.getMercadoPagoPayerDocNumber(),
                savedOrder.getBoletaClienteDni(),
                payer != null ? payer.dni() : null
        );
        String phone = isYape
                ? firstNonBlank(paymentDto.getMercadoPagoPayerPhone(), payer != null ? payer.phone() : null)
                : null;

        PaymentGatewayChargeRequest chargeRequest = new PaymentGatewayChargeRequest(
                verifiedAmount,
                "Pedido Pizza Hut #" + savedOrder.getId(),
                paymentDto.getMercadoPagoToken().trim(),
                mpMethodId,
                installments,
                payerEmail.trim(),
                firstNonBlank(paymentDto.getMercadoPagoPayerDocType(), "DNI"),
                docNumber,
                phone,
                isYape,
                "ORDER-" + savedOrder.getId(),
                "ph-order-" + savedOrder.getId() + "-" + UUID.randomUUID(),
                paymentDto.getMercadoPagoIssuerId(),
                savedOrder.getId()
        );

        return paymentGatewayClient.charge(chargeRequest);
    }

    private String firstNonBlank(String... values) {
        if (values == null) return null;
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }
}
