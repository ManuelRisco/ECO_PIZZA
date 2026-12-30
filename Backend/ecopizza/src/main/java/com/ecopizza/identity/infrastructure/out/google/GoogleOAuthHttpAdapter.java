package com.ecopizza.identity.infrastructure.out.google;

import com.ecopizza.identity.application.dto.GoogleConfigDTO;
import com.ecopizza.identity.application.dto.GoogleIdentityPayloadDTO;
import com.ecopizza.identity.application.port.out.GoogleIdentityProviderPort;
import com.ecopizza.shared.exception.BadRequestException;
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
import java.util.Locale;

@Component
public class GoogleOAuthHttpAdapter implements GoogleIdentityProviderPort {

    private static final Logger log = LoggerFactory.getLogger(GoogleOAuthHttpAdapter.class);

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    @Value("${app.google.client-id:}")
    private String googleClientId;

    @Value("${app.google.client-secret:}")
    private String googleClientSecret;

    @Value("${app.google.allow-dev-mode:true}")
    private boolean allowGoogleDevMode;

    @Override
    public boolean isCloudConfigured() {
        String cleanClientId = googleClientId != null ? googleClientId.trim() : "";
        return !cleanClientId.isEmpty() && !cleanClientId.startsWith("TU_GOOGLE_CLIENT_ID");
    }

    @Override
    public boolean isDevModeAvailable() {
        return allowGoogleDevMode && !isCloudConfigured();
    }

    @Override
    public GoogleConfigDTO getPublicConfig() {
        String cleanClientId = googleClientId != null ? googleClientId.trim() : "";
        boolean secretConfigured = googleClientSecret != null && !googleClientSecret.isBlank();
        boolean cloudConfigured = isCloudConfigured();
        return new GoogleConfigDTO(
                cloudConfigured ? cleanClientId : "",
                cloudConfigured,
                secretConfigured,
                allowGoogleDevMode && !cloudConfigured
        );
    }

    @Override
    public GoogleIdentityPayloadDTO verifyIdToken(String idToken) {
        try {
            String url = "https://oauth2.googleapis.com/tokeninfo?id_token="
                    + URLEncoder.encode(idToken, StandardCharsets.UTF_8);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(8))
                    .GET()
                    .build();
            HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                throw new BadRequestException("El token de Google no es v\u00e1lido o ha expirado.");
            }
            JsonNode json = objectMapper.readTree(res.body());
            String aud = json.path("aud").asText("");
            String cleanClientId = googleClientId != null ? googleClientId.trim() : "";
            if (!cleanClientId.isEmpty() && !cleanClientId.startsWith("TU_GOOGLE_CLIENT_ID") && !cleanClientId.equals(aud)) {
                throw new BadRequestException("El token de Google no corresponde a este cliente OAuth.");
            }
            String email = json.path("email").asText("").trim().toLowerCase(Locale.ROOT);
            boolean verified = "true".equalsIgnoreCase(json.path("email_verified").asText("false"));
            String name = json.path("name").asText("").trim();
            if (name.isEmpty()) {
                name = deriveDisplayNameFromEmail(email);
            }
            String sub = json.path("sub").asText("");
            return new GoogleIdentityPayloadDTO(email, name, sub, verified);
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Error al verificar id_token con Google: {}", ex.getMessage());
            throw new BadRequestException("No se pudo verificar la credencial con los servidores de Google.");
        }
    }

    @Override
    public GoogleIdentityPayloadDTO verifyAccessToken(String accessToken) {
        try {
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://www.googleapis.com/oauth2/v3/userinfo"))
                    .header("Authorization", "Bearer " + accessToken)
                    .timeout(Duration.ofSeconds(8))
                    .GET()
                    .build();
            HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() != 200) {
                throw new BadRequestException("El token de acceso de Google es inv\u00e1lido o ha expirado.");
            }
            JsonNode json = objectMapper.readTree(res.body());
            String email = json.path("email").asText("").trim().toLowerCase(Locale.ROOT);
            boolean verified = json.path("email_verified").asBoolean(true);
            String name = json.path("name").asText("").trim();
            if (name.isEmpty()) {
                name = deriveDisplayNameFromEmail(email);
            }
            String sub = json.path("sub").asText("");
            return new GoogleIdentityPayloadDTO(email, name, sub, verified);
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("Error al consultar userinfo de Google: {}", ex.getMessage());
            throw new BadRequestException("No se pudo obtener el perfil de Google.");
        }
    }

    private String deriveDisplayNameFromEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "Usuario Google";
        }
        String local = email.substring(0, email.indexOf('@'))
                .replace('.', ' ')
                .replace('_', ' ')
                .replace('-', ' ')
                .replaceAll("\\d+", " ")
                .trim();
        if (local.isBlank()) {
            return "Usuario Google";
        }
        String[] parts = local.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (!p.isEmpty()) {
                if (sb.length() > 0) sb.append(' ');
                sb.append(Character.toUpperCase(p.charAt(0)));
                if (p.length() > 1) {
                    sb.append(p.substring(1).toLowerCase(Locale.ROOT));
                }
            }
        }
        String result = sb.toString().trim();
        return result.length() >= 4 ? result : result + " Google";
    }
}
