package com.ecopizza.billing.infrastructure.out.reniec;

import com.ecopizza.billing.application.dto.DniLookupDTO;
import com.ecopizza.billing.application.dto.RucLookupDTO;
import com.ecopizza.billing.application.port.out.DniExternalProviderPort;
import com.ecopizza.billing.application.port.out.RucExternalProviderPort;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Component
public class DecolectaAndFallbackIdentityAdapter implements DniExternalProviderPort, RucExternalProviderPort {

    private static final Logger log = LoggerFactory.getLogger(DecolectaAndFallbackIdentityAdapter.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    @Value("${app.integrations.decolecta.url:${decolecta.api.url:https://api.decolecta.com/v1}}")
    private String decolectaApiUrl;

    @Value("${app.integrations.decolecta.token:${decolecta.api.token:}}")
    private String decolectaApiToken;

    @Override
    public Optional<DniLookupDTO> lookupDni(String dni) {
        DniLookupDTO primary = tryDecolectaApi(dni);
        if (primary != null) {
            return Optional.of(primary);
        }
        return Optional.ofNullable(tryLiveReniecFallback(dni));
    }

    @Override
    public Optional<RucLookupDTO> lookupRuc(String ruc) {
        RucLookupDTO primary = tryDecolectaRucApi(ruc);
        if (primary != null) {
            return Optional.of(primary);
        }
        return Optional.ofNullable(tryPublicRucFallback(ruc));
    }

    private RucLookupDTO tryDecolectaRucApi(String ruc) {
        if (decolectaApiUrl == null || decolectaApiUrl.isBlank() || decolectaApiToken == null || decolectaApiToken.isBlank()) {
            return null;
        }
        String baseUrl = decolectaApiUrl.trim().replaceAll("/+$", "");
        String token = decolectaApiToken.trim();
        String[] authHeaders = new String[]{
            "Bearer " + token,
            token.startsWith("sk_") ? "Bearer " + token : "Bearer sk_" + token
        };
        String[] paths = new String[]{
            "/sunat/ruc?numero=" + ruc,
            "/sunat/ruc/full?numero=" + ruc
        };

        for (String path : paths) {
            for (String authHeader : authHeaders) {
                try {
                    HttpRequest req = HttpRequest.newBuilder()
                            .uri(URI.create(baseUrl + path))
                            .header("Authorization", authHeader)
                            .header("Referer", "https://api.decolecta.com")
                            .header("Accept", "application/json")
                            .header("User-Agent", "EcoPizzaMVP/1.0")
                            .timeout(Duration.ofSeconds(8))
                            .GET()
                            .build();

                    HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                    if (resp.statusCode() == 200 && resp.body() != null && !resp.body().isBlank()) {
                        RucLookupDTO parsed = parseRucJson(ruc, objectMapper.readTree(resp.body()), "DECOLECTA_SUNAT");
                        if (parsed != null) {
                            log.info("RUC {} consultado exitosamente desde Decolecta API: {}", ruc, parsed.razonSocial());
                            return parsed;
                        }
                    } else {
                        log.debug("Decolecta API devolvi\u00f3 HTTP {} para RUC {} ({}): {}", resp.statusCode(), ruc, path, resp.body());
                    }
                } catch (Exception ex) {
                    log.debug("Aviso al consultar Decolecta API para RUC {}: {}", ruc, ex.getMessage());
                }
            }
        }
        return null;
    }

    private RucLookupDTO tryPublicRucFallback(String ruc) {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://api.apis.net.pe/v1/ruc?numero=" + ruc))
                    .header("Accept", "application/json")
                    .header("User-Agent", "Mozilla/5.0")
                    .timeout(Duration.ofSeconds(8))
                    .GET()
                    .build();

            HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200 && resp.body() != null && !resp.body().isBlank()) {
                RucLookupDTO parsed = parseRucJson(ruc, objectMapper.readTree(resp.body()), "SUNAT_PERU");
                if (parsed != null) {
                    log.info("RUC {} consultado exitosamente mediante servicio SUNAT secundario: {}", ruc, parsed.razonSocial());
                    return parsed;
                }
            }
        } catch (Exception ex) {
            log.debug("Aviso en consulta SUNAT secundaria para RUC {}: {}", ruc, ex.getMessage());
        }
        return null;
    }

    private RucLookupDTO parseRucJson(String ruc, JsonNode json, String source) {
        if (json == null || json.isMissingNode()) return null;
        String razonSocial = firstNonBlank(
                json.path("razon_social").asText(null),
                json.path("razonSocial").asText(null),
                json.path("nombre").asText(null),
                json.path("nombre_o_razon_social").asText(null)
        );
        if (razonSocial == null || razonSocial.isBlank()) {
            return null;
        }
        String distrito = firstNonBlank(json.path("distrito").asText(null));
        String provincia = firstNonBlank(json.path("provincia").asText(null));
        String departamento = firstNonBlank(json.path("departamento").asText(null));
        String direccion = firstNonBlank(
                json.path("direccion").asText(null),
                json.path("direccion_completa").asText(null),
                json.path("domicilio_fiscal").asText(null)
        );
        if (direccion != null && (direccion.equals("-") || direccion.equals("--"))) {
            direccion = null;
        }
        if (direccion != null && distrito != null && !direccion.toUpperCase(Locale.ROOT).contains(distrito.toUpperCase(Locale.ROOT))) {
            StringBuilder fullAddr = new StringBuilder(direccion.trim());
            fullAddr.append(" - ").append(distrito.trim());
            if (provincia != null && !provincia.isBlank()) {
                fullAddr.append(" - ").append(provincia.trim());
            }
            if (departamento != null && !departamento.isBlank()) {
                fullAddr.append(" - ").append(departamento.trim());
            }
            direccion = fullAddr.toString();
        }
        String estado = firstNonBlank(json.path("estado").asText(null));
        String condicion = firstNonBlank(json.path("condicion").asText(null));

        return new RucLookupDTO(
                ruc,
                razonSocial.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT),
                direccion != null ? direccion.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT) : "",
                estado != null ? estado.trim().toUpperCase(Locale.ROOT) : "",
                condicion != null ? condicion.trim().toUpperCase(Locale.ROOT) : "",
                distrito != null ? distrito.trim().toUpperCase(Locale.ROOT) : "",
                provincia != null ? provincia.trim().toUpperCase(Locale.ROOT) : "",
                departamento != null ? departamento.trim().toUpperCase(Locale.ROOT) : "",
                source
        );
    }

    private DniLookupDTO tryDecolectaApi(String dni) {
        if (decolectaApiUrl == null || decolectaApiUrl.isBlank() || decolectaApiToken == null || decolectaApiToken.isBlank()) {
            return null;
        }
        String baseUrl = decolectaApiUrl.trim().replaceAll("/+$", "");
        String token = decolectaApiToken.trim();
        String[] authHeaders = new String[]{
            "Bearer " + token,
            token.startsWith("sk_") ? "Bearer " + token : "Bearer sk_" + token
        };

        for (String authHeader : authHeaders) {
            try {
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create(baseUrl + "/reniec/dni?numero=" + dni))
                        .header("Authorization", authHeader)
                        .header("Referer", "https://api.decolecta.com")
                        .header("Accept", "application/json")
                        .header("User-Agent", "PizzaHutMVP/1.0")
                        .timeout(Duration.ofSeconds(8))
                        .GET()
                        .build();

                HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200 && resp.body() != null && !resp.body().isBlank()) {
                    JsonNode json = objectMapper.readTree(resp.body());
                    String nombres = firstNonBlank(
                            json.path("first_name").asText(null),
                            json.path("nombres").asText(null)
                    );
                    String apPaterno = firstNonBlank(
                            json.path("first_last_name").asText(null),
                            json.path("apellidoPaterno").asText(null),
                            json.path("apellido_paterno").asText(null)
                    );
                    String apMaterno = firstNonBlank(
                            json.path("second_last_name").asText(null),
                            json.path("apellidoMaterno").asText(null),
                            json.path("apellido_materno").asText(null)
                    );
                    String fullName = firstNonBlank(
                            json.path("full_name").asText(null),
                            json.path("nombreCompleto").asText(null),
                            json.path("nombre_completo").asText(null)
                    );

                    if ((fullName == null || fullName.isBlank()) && nombres != null) {
                        fullName = (nombres + " " + (apPaterno != null ? apPaterno : "") + " " + (apMaterno != null ? apMaterno : ""))
                                .trim().replaceAll("\\s+", " ");
                    }
                    if (fullName != null && !fullName.isBlank()) {
                        log.info("DNI {} consultado exitosamente desde Decolecta API: {}", dni, fullName);
                        return new DniLookupDTO(
                                dni,
                                nombres != null ? nombres.trim() : fullName.trim(),
                                apPaterno != null ? apPaterno.trim() : "",
                                apMaterno != null ? apMaterno.trim() : "",
                                fullName.trim().replaceAll("\\s+", " "),
                                "DECOLECTA_RENIEC"
                        );
                    }
                } else {
                    log.debug("Decolecta API devolvi\u00f3 HTTP {} para DNI {}: {}", resp.statusCode(), dni, resp.body());
                }
            } catch (Exception ex) {
                log.debug("Aviso al consultar Decolecta API para DNI {}: {}", dni, ex.getMessage());
            }
        }
        return null;
    }

    private DniLookupDTO tryLiveReniecFallback(String dni) {
        try {
            String url = "https://eldni.com/pe/buscar-datos-por-dni";
            HttpRequest getReq = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                    .timeout(Duration.ofSeconds(8))
                    .GET()
                    .build();

            HttpResponse<String> getResp = httpClient.send(getReq, HttpResponse.BodyHandlers.ofString());
            if (getResp.statusCode() != 200 || getResp.body() == null) {
                return null;
            }

            Matcher tokenMatcher = Pattern.compile("name=\"_token\"\\s+value=\"([^\"]+)\"").matcher(getResp.body());
            if (!tokenMatcher.find()) {
                return null;
            }
            String csrfToken = tokenMatcher.group(1);
            List<String> setCookies = getResp.headers().allValues("Set-Cookie");
            String cookieHeader = setCookies.stream()
                    .map(c -> c.split(";", 2)[0])
                    .collect(Collectors.joining("; "));

            String formData = "_token=" + URLEncoder.encode(csrfToken, StandardCharsets.UTF_8)
                    + "&dni=" + URLEncoder.encode(dni, StandardCharsets.UTF_8);

            HttpRequest postReq = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .header("Cookie", cookieHeader)
                    .header("Referer", url)
                    .timeout(Duration.ofSeconds(8))
                    .POST(HttpRequest.BodyPublishers.ofString(formData))
                    .build();

            HttpResponse<String> postResp = httpClient.send(postReq, HttpResponse.BodyHandlers.ofString());
            if (postResp.statusCode() == 200 && postResp.body() != null) {
                String html = postResp.body();
                String nombres = extractInputValue(html, "nombres");
                String apPaterno = extractInputValue(html, "apellidop");
                String apMaterno = extractInputValue(html, "apellidom");
                String completos = extractInputValue(html, "completos");

                if ((completos == null || completos.isBlank()) && nombres != null && !nombres.isBlank()) {
                    completos = (nombres + " " + (apPaterno != null ? apPaterno : "") + " " + (apMaterno != null ? apMaterno : ""))
                            .trim().replaceAll("\\s+", " ");
                }
                if (completos != null && !completos.isBlank()) {
                    log.info("DNI {} consultado exitosamente mediante servicio RENIEC secundario: {}", dni, completos);
                    return new DniLookupDTO(
                            dni,
                            nombres != null ? nombres.trim() : completos.trim(),
                            apPaterno != null ? apPaterno.trim() : "",
                            apMaterno != null ? apMaterno.trim() : "",
                            completos.trim().replaceAll("\\s+", " "),
                            "RENIEC_PERU"
                    );
                }
            }
        } catch (Exception ex) {
            log.debug("Aviso en consulta RENIEC secundaria para DNI {}: {}", dni, ex.getMessage());
        }
        return null;
    }

    private String extractInputValue(String html, String inputId) {
        Matcher m = Pattern.compile("<input[^>]*id=\"" + Pattern.quote(inputId) + "\"[^>]*value=\"([^\"]+)\"", Pattern.CASE_INSENSITIVE).matcher(html);
        if (m.find()) {
            return m.group(1).trim();
        }
        return null;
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
