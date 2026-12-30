package com.ecopizza.payments.infrastructure.out.mercadopago;

import com.ecopizza.payments.application.dto.MercadoPagoChargeResultDTO;
import com.ecopizza.payments.application.port.out.PaymentGatewayClientPort;
import com.ecopizza.payments.domain.model.PaymentGatewayChargeRequest;
import com.ecopizza.shared.exception.BadRequestException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

@Component
public class MercadoPagoHttpAdapter implements PaymentGatewayClientPort {

    private static final Logger log = LoggerFactory.getLogger(MercadoPagoHttpAdapter.class);
    private static final String MP_PAYMENTS_URL = "https://api.mercadopago.com/v1/payments";

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(12))
            .build();

    @Value("${mercadopago.public.key:}")
    private String publicKey;

    @Value("${mercadopago.access.token:}")
    private String accessToken;

    @Value("${mercadopago.sandbox.mode:true}")
    private boolean sandboxMode;

    @Override
    public boolean isConfigured() {
        String pk = publicKey != null ? publicKey.trim() : "";
        String at = accessToken != null ? accessToken.trim() : "";
        return !pk.isEmpty()
                && !at.isEmpty()
                && !pk.startsWith("tu_")
                && !at.startsWith("tu_")
                && !pk.startsWith("TU_")
                && !at.startsWith("TU_");
    }

    @Override
    public String getPublicKey() {
        return isConfigured() ? publicKey.trim() : "";
    }

    @Override
    public boolean isSandboxMode() {
        if (!isConfigured()) {
            return true;
        }
        String pk = publicKey != null ? publicKey.trim() : "";
        String at = accessToken != null ? accessToken.trim() : "";
        return sandboxMode || pk.startsWith("TEST-") || at.startsWith("TEST-");
    }

    @Override
    public MercadoPagoChargeResultDTO charge(PaymentGatewayChargeRequest request) {
        Map<String, Object> payer = new LinkedHashMap<>();
        payer.put("email", request.payerEmail());

        if (request.identificationNumber() != null && request.identificationNumber().matches("^\\d{8,12}$")) {
            Map<String, Object> identification = new LinkedHashMap<>();
            identification.put("type", request.identificationType());
            identification.put("number", request.identificationNumber());
            payer.put("identification", identification);
        }

        if (request.yape() && request.phoneNumber() != null && !request.phoneNumber().isBlank()) {
            Map<String, Object> phoneMap = new LinkedHashMap<>();
            phoneMap.put("area_code", "+51");
            phoneMap.put("number", request.phoneNumber().replaceAll("\\D", ""));
            payer.put("phone", phoneMap);
        }

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("transaction_amount", request.amount());
        body.put("token", request.token());
        body.put("description", request.description());
        body.put("installments", request.installments());
        body.put("payment_method_id", request.paymentMethodId());
        if (!request.yape() && request.issuerId() != null && !request.issuerId().isBlank()) {
            try {
                body.put("issuer_id", Long.parseLong(request.issuerId().trim()));
            } catch (NumberFormatException ignored) {
                body.put("issuer_id", request.issuerId().trim());
            }
        }
        body.put("external_reference", request.externalReference());
        body.put("payer", payer);

        try {
            String jsonBody = objectMapper.writeValueAsString(body);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(MP_PAYMENTS_URL))
                    .header("Authorization", "Bearer " + accessToken.trim())
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .header("X-Idempotency-Key", request.idempotencyKey())
                    .timeout(Duration.ofSeconds(20))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            JsonNode json = response.body() != null && !response.body().isBlank()
                    ? objectMapper.readTree(response.body())
                    : null;

            if (response.statusCode() >= 200 && response.statusCode() < 300 && json != null) {
                String mpId = json.path("id").asText("");
                String status = json.path("status").asText("rejected").toLowerCase(Locale.ROOT);
                String statusDetail = json.path("status_detail").asText("");
                String resolvedMethod = json.path("payment_method_id").asText(request.paymentMethodId());

                log.info("Respuesta Mercado Pago para pedido #{}: id={}, status={}, detail={}, method={}",
                        request.orderId(), mpId, status, statusDetail, resolvedMethod);

                if ("approved".equalsIgnoreCase(status)) {
                    String txId = "MP-" + mpId;
                    return new MercadoPagoChargeResultDTO(
                            true,
                            mpId,
                            "approved",
                            statusDetail,
                            resolvedMethod,
                            txId,
                            "Pago aprobado por Mercado Pago (" + txId + ")"
                    );
                }

                String friendlyReason = translateStatusDetail(status, statusDetail);
                throw new BadRequestException("Pago rechazado por Mercado Pago: " + friendlyReason);
            }

            String apiError = extractMercadoPagoError(json, response.statusCode());
            log.warn("Error HTTP {} de Mercado Pago al cobrar pedido #{}: {}", response.statusCode(), request.orderId(), apiError);
            throw new BadRequestException("Mercado Pago no pudo procesar el pago: " + apiError);
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Error de conexi\u00f3n con Mercado Pago para pedido #{}: {}", request.orderId(), ex.getMessage());
            throw new BadRequestException("No se pudo conectar con la pasarela de Mercado Pago. Int\u00e9ntalo nuevamente en unos segundos.");
        }
    }

    private String extractMercadoPagoError(JsonNode json, int statusCode) {
        if (json == null) {
            return "Error de comunicaci\u00f3n (HTTP " + statusCode + ")";
        }
        String msg = json.path("message").asText("");
        if (json.has("cause") && json.get("cause").isArray() && !json.get("cause").isEmpty()) {
            JsonNode firstCause = json.get("cause").get(0);
            String desc = firstCause.path("description").asText("");
            String code = firstCause.path("code").asText("");
            if (!desc.isBlank()) {
                return desc + (code.isBlank() ? "" : " (c\u00f3digo " + code + ")");
            }
        }
        return !msg.isBlank() ? msg : "Solicitud rechazada (HTTP " + statusCode + ")";
    }

    private String translateStatusDetail(String status, String detail) {
        if (detail == null) detail = "";
        return switch (detail) {
            case "cc_rejected_insufficient_amount" -> "Fondos insuficientes en la tarjeta.";
            case "cc_rejected_bad_filled_security_code" -> "El c\u00f3digo de seguridad (CVV) es incorrecto.";
            case "cc_rejected_bad_filled_date" -> "La fecha de vencimiento de la tarjeta es inv\u00e1lida.";
            case "cc_rejected_bad_filled_card_number" -> "Revisa el n\u00famero de tarjeta ingresado.";
            case "cc_rejected_bad_filled_other" -> "Revisa los datos ingresados de la tarjeta.";
            case "cc_rejected_call_for_authorize" -> "Debes autorizar este pago con tu banco emisor.";
            case "cc_rejected_card_disabled" -> "Tu tarjeta no est\u00e1 habilitada para compras online.";
            case "cc_rejected_duplicated_payment" -> "Ya realizaste un pago por ese mismo monto recientemente.";
            case "cc_rejected_high_risk" -> "Pago rechazado por pol\u00edticas antifraude de Mercado Pago.";
            case "cc_rejected_max_attempts" -> "Superaste el l\u00edmite de intentos permitidos con esta tarjeta.";
            case "cc_rejected_other_reason" -> "Tu banco o emisor no proces\u00f3 el pago. Prueba con otro medio.";
            case "pending_contingency", "in_process", "pending_review_manual" -> "El pago qued\u00f3 pendiente de revisi\u00f3n por Mercado Pago. Intenta con otra tarjeta.";
            default -> "Estado '" + status + "'" + (!detail.isBlank() ? " (" + detail + ")" : "") + ". Verifica los datos e int\u00e9ntalo nuevamente.";
        };
    }
}
