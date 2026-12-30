package com.ecopizza.billing.infrastructure.out.nubefact;

import com.ecopizza.billing.application.port.out.ElectronicBillingProviderPort;
import com.ecopizza.billing.domain.model.NubefactSubmissionResult;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToIntFunction;

@Component
public class NubefactHttpAdapter implements ElectronicBillingProviderPort {

    private static final Logger log = LoggerFactory.getLogger(NubefactHttpAdapter.class);
    private static final int TIPO_COMPROBANTE_FACTURA = 1;
    private static final int TIPO_COMPROBANTE_BOLETA = 2;
    private static final int TIPO_COMPROBANTE_NOTA_CREDITO = 3;
    private static final int TIPO_NC_ANULACION_OPERACION = 1;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    @Value("${app.integrations.nubefact.url:${nubefact.api.url:}}")
    private String nubefactApiUrl;

    @Value("${app.integrations.nubefact.token:${nubefact.api.token:}}")
    private String nubefactApiToken;

    @Override
    public boolean isConfigured() {
        return nubefactApiUrl != null && !nubefactApiUrl.isBlank()
                && nubefactApiToken != null && !nubefactApiToken.isBlank();
    }

    @Override
    public NubefactSubmissionResult emitDocument(int tipoComprobante,
                                                 String serie,
                                                 int startNumero,
                                                 String clienteTipoDoc,
                                                 String clienteDoc,
                                                 String clienteNombre,
                                                 String clienteDireccion,
                                                 String fechaEmision,
                                                 BigDecimal totalGravada,
                                                 BigDecimal totalIgv,
                                                 BigDecimal total,
                                                 List<Map<String, Object>> items,
                                                 Integer orderId) {
        if (!isConfigured()) {
            return new NubefactSubmissionResult(false, serie, startNumero, null, null, null, null, null, null, null);
        }

        boolean isFactura = tipoComprobante == TIPO_COMPROBANTE_FACTURA;
        int usedNumero = startNumero;
        String lastError = null;

        for (int attempt = 0; attempt < 20; attempt++) {
            int candidateNumero = startNumero + attempt;
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("operacion", "generar_comprobante");
            payload.put("tipo_de_comprobante", tipoComprobante);
            payload.put("serie", serie);
            payload.put("numero", candidateNumero);
            payload.put("sunat_transaction", 1);
            payload.put("cliente_tipo_de_documento", clienteTipoDoc);
            payload.put("cliente_numero_de_documento", clienteDoc);
            payload.put("cliente_denominacion", clienteNombre);
            payload.put("cliente_direccion", clienteDireccion);
            payload.put("fecha_de_emision", fechaEmision);
            payload.put("moneda", 1);
            payload.put("porcentaje_de_igv", 18);
            payload.put("total_gravada", totalGravada);
            payload.put("total_igv", totalIgv);
            payload.put("total", total);
            payload.put("enviar_automaticamente_a_la_sunat", false);
            payload.put("enviar_automaticamente_al_cliente", false);
            payload.put("items", items);

            try {
                String jsonBody = objectMapper.writeValueAsString(payload);
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(nubefactApiUrl.trim()))
                        .header("Authorization", nubefactApiToken.trim())
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json")
                        .timeout(Duration.ofSeconds(15))
                        .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                        .build();

                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200 || resp.statusCode() == 201) {
                    JsonNode bodyJson = objectMapper.readTree(resp.body());
                    if (!bodyJson.has("errors")) {
                        usedNumero = candidateNumero;
                        log.info("{} {}-{} emitida exitosamente en Nubefact para el pedido #{}.",
                                isFactura ? "Factura Electr\u00f3nica" : "Boleta Electr\u00f3nica",
                                serie, String.format("%06d", usedNumero), orderId);
                        return new NubefactSubmissionResult(
                                true,
                                serie,
                                usedNumero,
                                bodyJson.path("enlace_del_pdf").asText(null),
                                bodyJson.path("enlace_del_xml").asText(null),
                                bodyJson.path("enlace_del_cdr").asText(null),
                                bodyJson.path("enlace").asText(null),
                                bodyJson.path("codigo_hash").asText(null),
                                bodyJson.path("cadena_para_codigo_qr").asText(null),
                                null
                        );
                    } else {
                        lastError = bodyJson.path("errors").asText();
                    }
                } else {
                    String respText = resp.body() != null ? resp.body() : "";
                    lastError = respText;
                    if (respText.contains("ya existe") || respText.contains("\"codigo\":23")) {
                        continue;
                    }
                    log.warn("Respuesta HTTP {} de Nubefact al emitir {} para pedido #{}: {}",
                            resp.statusCode(), isFactura ? "factura" : "boleta", orderId, respText);
                    break;
                }
            } catch (Exception ex) {
                lastError = ex.getMessage();
                log.error("Error de red al conectar con Nubefact para pedido #{}: {}", orderId, ex.getMessage());
                break;
            }
        }

        return new NubefactSubmissionResult(false, serie, usedNumero, null, null, null, null, null, null, lastError);
    }

    @Override
    public NubefactSubmissionResult emitCreditNote(List<String> seriesToTry,
                                                   ToIntFunction<String> nextNumberSupplier,
                                                   boolean isFacturaModificada,
                                                   String boletaSerie,
                                                   int boletaNumero,
                                                   String clienteDoc,
                                                   String clienteNombre,
                                                   String clienteDireccion,
                                                   String fechaEmision,
                                                   BigDecimal totalGravada,
                                                   BigDecimal totalIgv,
                                                   BigDecimal total,
                                                   String motivo,
                                                   List<Map<String, Object>> items,
                                                   Integer orderId) {
        String primarySerie = seriesToTry.get(0);
        int defaultNum = nextNumberSupplier.applyAsInt(primarySerie);
        if (!isConfigured()) {
            return new NubefactSubmissionResult(false, primarySerie, defaultNum, null, null, null, null, null, null, null);
        }

        String boletaComprobante = boletaSerie + "-" + String.format("%06d", boletaNumero);
        String usedSerie = primarySerie;
        int usedNumero = defaultNum;
        String lastError = null;

        seriesLoop:
        for (String candidateSerie : seriesToTry) {
            int startNum = nextNumberSupplier.applyAsInt(candidateSerie);
            for (int attempt = 0; attempt < 20; attempt++) {
                int candidateNumero = startNum + attempt;
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("operacion", "generar_comprobante");
                payload.put("tipo_de_comprobante", TIPO_COMPROBANTE_NOTA_CREDITO);
                payload.put("serie", candidateSerie);
                payload.put("numero", candidateNumero);
                payload.put("sunat_transaction", 1);
                payload.put("cliente_tipo_de_documento", isFacturaModificada ? "6" : "1");
                payload.put("cliente_numero_de_documento", clienteDoc);
                payload.put("cliente_denominacion", clienteNombre);
                payload.put("cliente_direccion", clienteDireccion);
                payload.put("fecha_de_emision", fechaEmision);
                payload.put("moneda", 1);
                payload.put("porcentaje_de_igv", 18);
                payload.put("total_gravada", totalGravada);
                payload.put("total_igv", totalIgv);
                payload.put("total", total);
                payload.put("observaciones", motivo);
                payload.put("documento_que_se_modifica_tipo", isFacturaModificada ? TIPO_COMPROBANTE_FACTURA : TIPO_COMPROBANTE_BOLETA);
                payload.put("documento_que_se_modifica_serie", boletaSerie);
                payload.put("documento_que_se_modifica_numero", boletaNumero);
                payload.put("tipo_de_nota_de_credito", TIPO_NC_ANULACION_OPERACION);
                payload.put("enviar_automaticamente_a_la_sunat", false);
                payload.put("enviar_automaticamente_al_cliente", false);
                payload.put("items", items);

                try {
                    String jsonBody = objectMapper.writeValueAsString(payload);
                    HttpRequest req = HttpRequest.newBuilder()
                            .uri(URI.create(nubefactApiUrl.trim()))
                            .header("Authorization", nubefactApiToken.trim())
                            .header("Content-Type", "application/json")
                            .header("Accept", "application/json")
                            .timeout(Duration.ofSeconds(15))
                            .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8))
                            .build();

                    HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                    if (resp.statusCode() == 200 || resp.statusCode() == 201) {
                        JsonNode bodyJson = objectMapper.readTree(resp.body());
                        if (!bodyJson.has("errors")) {
                            usedSerie = candidateSerie;
                            usedNumero = candidateNumero;
                            log.info("Nota de Cr\u00e9dito Electr\u00f3nica {}-{} emitida en Nubefact anulando Boleta {} (Pedido #{}).",
                                    usedSerie, String.format("%06d", usedNumero), boletaComprobante, orderId);
                            return new NubefactSubmissionResult(
                                    true,
                                    usedSerie,
                                    usedNumero,
                                    bodyJson.path("enlace_del_pdf").asText(null),
                                    bodyJson.path("enlace_del_xml").asText(null),
                                    bodyJson.path("enlace_del_cdr").asText(null),
                                    bodyJson.path("enlace").asText(null),
                                    bodyJson.path("codigo_hash").asText(null),
                                    bodyJson.path("cadena_para_codigo_qr").asText(null),
                                    null
                            );
                        } else {
                            lastError = bodyJson.path("errors").asText();
                        }
                    } else {
                        String respText = resp.body() != null ? resp.body() : "";
                        lastError = respText;
                        if (respText.contains("ya existe") || respText.contains("\"codigo\":23")) {
                            continue;
                        }
                        String low = respText.toLowerCase(Locale.ROOT);
                        if (low.contains("serie") || low.contains("empezar con b") || low.contains("iniciar con b")) {
                            log.warn("Nubefact rechaz\u00f3 serie {} para Nota de Cr\u00e9dito sobre Boleta {}: {}. Reintentando serie alternativa.",
                                    candidateSerie, boletaComprobante, respText);
                            break;
                        }
                        log.warn("Respuesta HTTP {} de Nubefact al emitir Nota de Cr\u00e9dito para pedido #{}: {}", resp.statusCode(), orderId, respText);
                        break seriesLoop;
                    }
                } catch (Exception ex) {
                    lastError = ex.getMessage();
                    log.error("Error de red al emitir Nota de Cr\u00e9dito en Nubefact para pedido #{}: {}", orderId, ex.getMessage());
                    break seriesLoop;
                }
            }
        }

        return new NubefactSubmissionResult(false, usedSerie, usedNumero, null, null, null, null, null, null, lastError);
    }

    @Override
    public Optional<byte[]> downloadRemotePdf(String pdfUrl) {
        if (pdfUrl == null || (!pdfUrl.startsWith("https://www.nubefact.com/") && !pdfUrl.startsWith("https://nubefact.com/"))) {
            return Optional.empty();
        }
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(pdfUrl))
                    .header("User-Agent", "Mozilla/5.0")
                    .timeout(Duration.ofSeconds(15))
                    .GET()
                    .build();
            HttpResponse<byte[]> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofByteArray());
            if (resp.statusCode() == 200 && resp.body() != null && resp.body().length > 100) {
                return Optional.of(resp.body());
            }
        } catch (Exception ex) {
            log.warn("No se pudo descargar PDF remoto desde Nubefact ({}), generando PDF local: {}", pdfUrl, ex.getMessage());
        }
        return Optional.empty();
    }
}
