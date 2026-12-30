package com.ecopizza.notifications.infrastructure.out.mail;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Tests Unitarios: BrevoHttpEmailSenderAdapter")
class BrevoHttpEmailSenderAdapterTest {

    @Test
    @DisplayName("isOperational valida mailEnabled, apiKey y fallback de remitente a mailUsername")
    void isOperationalAndResolveFromAddress() {
        BrevoHttpEmailSenderAdapter adapter = new BrevoHttpEmailSenderAdapter();
        ReflectionTestUtils.setField(adapter, "mailEnabled", true);
        ReflectionTestUtils.setField(adapter, "configuredFrom", "");
        ReflectionTestUtils.setField(adapter, "mailUsername", "ecopizza.pe@gmail.com");
        ReflectionTestUtils.setField(adapter, "brevoApiKey", "");

        assertEquals("ecopizza.pe@gmail.com", adapter.resolveFromAddress());
        assertFalse(adapter.isOperational());

        ReflectionTestUtils.setField(adapter, "brevoApiKey", "xkeysib-demo-key");
        assertTrue(adapter.isOperational());

        ReflectionTestUtils.setField(adapter, "configuredFrom", "notificaciones@gmail.com");
        assertEquals("notificaciones@gmail.com", adapter.resolveFromAddress());
    }

    @Test
    @DisplayName("buildPayload arma JSON Brevo con y sin adjunto Base64")
    @SuppressWarnings("unchecked")
    void buildPayloadFormatsWithAndWithoutAttachment() {
        BrevoHttpEmailSenderAdapter adapter = new BrevoHttpEmailSenderAdapter();

        Map<String, Object> simple = adapter.buildPayload(
                "ecopizza@gmail.com",
                "Eco Pizza Notificaciones",
                List.of("cliente@gmail.com", "admin@gmail.com"),
                "Pedido #10 recibido",
                "<p>Hola</p>",
                null,
                null
        );

        Map<String, String> sender = (Map<String, String>) simple.get("sender");
        assertEquals("Eco Pizza Notificaciones", sender.get("name"));
        assertEquals("ecopizza@gmail.com", sender.get("email"));
        List<Map<String, String>> to = (List<Map<String, String>>) simple.get("to");
        assertEquals(2, to.size());
        assertEquals("cliente@gmail.com", to.get(0).get("email"));
        assertNull(simple.get("attachment"));

        byte[] pdfBytes = "%PDF-1.4 demo".getBytes(StandardCharsets.UTF_8);
        Map<String, Object> withPdf = adapter.buildPayload(
                "ecopizza@gmail.com",
                "Eco Pizza Facturación",
                List.of("cliente@gmail.com"),
                "Boleta BBB1-000010",
                "<p>Adjunto</p>",
                "boleta.pdf",
                pdfBytes
        );

        List<Map<String, String>> attachments = (List<Map<String, String>>) withPdf.get("attachment");
        assertNotNull(attachments);
        assertEquals(1, attachments.size());
        assertEquals("boleta.pdf", attachments.get(0).get("name"));
        assertEquals(Base64.getEncoder().encodeToString(pdfBytes), attachments.get(0).get("content"));
    }
}
