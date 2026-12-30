package com.ecopizza.shared.infrastructure.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.LoggingEvent;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Tests Unitarios: SupabaseErrorLogAppender y SupabaseErrorLogSyncService")
class SupabaseErrorLogSyncServiceTest {

    private HttpServer server;
    private int port;
    private List<RecordedRequest> requests;

    private record RecordedRequest(String method, String path, String apiKey, String authorization, String upsert, String contentType, String body) {
    }

    @BeforeEach
    void setUp() throws IOException {
        SupabaseErrorLogAppender.resetForTests();
        requests = new CopyOnWriteArrayList<>();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        port = server.getAddress().getPort();
    }

    @AfterEach
    void tearDown() {
        SupabaseErrorLogAppender.resetForTests();
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    @DisplayName("Con clave sb_secret_ crea bucket privado y sube YYYY-MM/DD/errors.txt sin Authorization Bearer")
    void syncsWithSbSecretKeyCreatesPrivateBucketAndUploadsMonthlyDailyTxt() {
        server.createContext("/", exchange -> {
            RecordedRequest rec = captureRequest(exchange);
            if ("POST".equals(rec.method) && "/storage/v1/bucket".equals(rec.path)) {
                respond(exchange, 201, "{\"name\":\"ecopizza-logs\"}");
            } else if ("GET".equals(rec.method) && "/storage/v1/object/authenticated/ecopizza-logs/2026-12/30/errors.txt".equals(rec.path)) {
                respond(exchange, 404, "{\"statusCode\":\"404\",\"error\":\"not_found\"}");
            } else if ("POST".equals(rec.method) && "/storage/v1/object/ecopizza-logs/2026-12/30/errors.txt".equals(rec.path)) {
                respond(exchange, 200, "{\"Key\":\"ecopizza-logs/2026-12/30/errors.txt\"}");
            } else {
                respond(exchange, 404, "unexpected");
            }
        });
        server.start();

        SupabaseErrorLogSyncService service = new SupabaseErrorLogSyncService(
                "http://127.0.0.1:" + port,
                "sb_secret_test_key_123",
                "ecopizza-logs",
                5000L,
                HttpClient.newHttpClient()
        );

        service.init();
        service.enqueue(LocalDate.of(2026, 12, 30), "2026-12-30 14:30:00.000 [ERROR] [main] c.e.Test - Fallo de prueba");
        service.flushAllPending();
        service.shutdown();

        RecordedRequest bucketReq = requests.stream()
                .filter(r -> "/storage/v1/bucket".equals(r.path))
                .findFirst()
                .orElseThrow();
        assertTrue(bucketReq.body.contains("\"public\":false"));
        assertEquals("sb_secret_test_key_123", bucketReq.apiKey);
        assertNull(bucketReq.authorization);

        RecordedRequest uploadReq = requests.stream()
                .filter(r -> "POST".equals(r.method) && r.path.endsWith("/2026-12/30/errors.txt"))
                .findFirst()
                .orElseThrow();
        assertEquals("true", uploadReq.upsert);
        assertEquals("text/plain; charset=utf-8", uploadReq.contentType);
        assertEquals("sb_secret_test_key_123", uploadReq.apiKey);
        assertNull(uploadReq.authorization);
        assertTrue(uploadReq.body.contains("Fallo de prueba"));
    }

    @Test
    @DisplayName("Preserva logs previos del mismo día al reiniciar instancia y soporta clave JWT legacy")
    void preservesExistingCloudLogsOnRestartAndSupportsLegacyJwtKey() {
        server.createContext("/", exchange -> {
            RecordedRequest rec = captureRequest(exchange);
            if ("POST".equals(rec.method) && "/storage/v1/bucket".equals(rec.path)) {
                respond(exchange, 409, "{\"error\":\"Duplicate\"}");
            } else if ("GET".equals(rec.method) && "/storage/v1/object/authenticated/ecopizza-logs/2026-12/30/errors.txt".equals(rec.path)) {
                respond(exchange, 200, "2026-12-30 10:00:00.000 [ERROR] previo en la nube\n");
            } else if ("POST".equals(rec.method) && "/storage/v1/object/ecopizza-logs/2026-12/30/errors.txt".equals(rec.path)) {
                respond(exchange, 200, "{\"Key\":\"ok\"}");
            } else {
                respond(exchange, 404, "unexpected");
            }
        });
        server.start();

        String legacyJwt = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.legacy";
        SupabaseErrorLogSyncService service = new SupabaseErrorLogSyncService(
                "http://127.0.0.1:" + port,
                legacyJwt,
                "ecopizza-logs",
                5000L,
                HttpClient.newHttpClient()
        );

        service.init();
        service.enqueue(LocalDate.of(2026, 12, 30), "2026-12-30 18:10:00.000 [ERROR] nuevo error post reinicio");
        service.flushAllPending();
        service.shutdown();

        RecordedRequest uploadReq = requests.stream()
                .filter(r -> "POST".equals(r.method) && r.path.endsWith("/2026-12/30/errors.txt"))
                .findFirst()
                .orElseThrow();
        assertEquals("Bearer " + legacyJwt, uploadReq.authorization);

        int prevIdx = uploadReq.body.indexOf("previo en la nube");
        int markerIdx = uploadReq.body.indexOf("Nueva instancia / reinicio del servidor");
        int newIdx = uploadReq.body.indexOf("nuevo error post reinicio");
        assertTrue(prevIdx >= 0 && markerIdx > prevIdx && newIdx > markerIdx);
    }

    @Test
    @DisplayName("Appender encola errores de arranque hasta attachSink e ignora provider=local")
    void appenderEarlyStartupBufferDrainsOnAttachAndIgnoresLocalProvider() {
        LoggerContext context = new LoggerContext();
        long timestamp = Instant.parse("2026-12-30T23:00:00Z").toEpochMilli();

        SupabaseErrorLogAppender localAppender = new SupabaseErrorLogAppender();
        localAppender.setContext(context);
        localAppender.setProvider("local");
        localAppender.start();

        localAppender.doAppend(buildEvent(context, Level.ERROR, "no debe viajar a supabase", timestamp));

        List<String> captured = Collections.synchronizedList(new ArrayList<>());
        List<LocalDate> capturedDates = Collections.synchronizedList(new ArrayList<>());
        SupabaseErrorLogAppender.attachSink((date, line) -> {
            capturedDates.add(date);
            captured.add(line);
        });
        assertTrue(captured.isEmpty());

        SupabaseErrorLogAppender.detachSink();

        SupabaseErrorLogAppender cloudAppender = new SupabaseErrorLogAppender();
        cloudAppender.setContext(context);
        cloudAppender.setProvider("supabase");
        cloudAppender.start();

        cloudAppender.doAppend(buildEvent(context, Level.ERROR, "error temprano arranque", timestamp));
        assertTrue(captured.isEmpty());

        SupabaseErrorLogAppender.attachSink((date, line) -> {
            capturedDates.add(date);
            captured.add(line);
        });

        assertEquals(1, captured.size());
        assertTrue(captured.get(0).contains("error temprano arranque"));
        assertEquals(Instant.ofEpochMilli(timestamp).atZone(ZoneId.of("America/Lima")).toLocalDate(), capturedDates.get(0));

        localAppender.stop();
        cloudAppender.stop();
        context.stop();
    }

    @Test
    @DisplayName("Errores HTTP 5xx de Supabase no lanzan excepciones y abortan escritura ciega")
    void non2xxSupabaseResponsesDoNotThrowExceptions() {
        server.createContext("/", exchange -> {
            RecordedRequest rec = captureRequest(exchange);
            if ("POST".equals(rec.method) && "/storage/v1/bucket".equals(rec.path)) {
                respond(exchange, 201, "{\"name\":\"ecopizza-logs\"}");
            } else if ("GET".equals(rec.method)) {
                respond(exchange, 503, "{\"error\":\"service unavailable\"}");
            } else {
                respond(exchange, 500, "{\"error\":\"unexpected post\"}");
            }
        });
        server.start();

        SupabaseErrorLogSyncService service = new SupabaseErrorLogSyncService(
                "http://127.0.0.1:" + port,
                "sb_secret_test_key_123",
                "ecopizza-logs",
                5000L,
                HttpClient.newHttpClient()
        );

        assertDoesNotThrow(() -> {
            service.init();
            service.enqueue(LocalDate.of(2026, 12, 30), "2026-12-30 15:00:00.000 [ERROR] error con falla de red");
            service.flushAllPending();
            service.shutdown();
        });

        boolean anyObjectPost = requests.stream()
                .anyMatch(r -> "POST".equals(r.method) && r.path.contains("/storage/v1/object/"));
        assertFalse(anyObjectPost, "No debe sobrescribir el log remoto si la lectura previa falló con 5xx");
    }

    private LoggingEvent buildEvent(LoggerContext context, Level level, String message, long timestamp) {
        LoggingEvent event = new LoggingEvent();
        event.setLoggerContext(context);
        event.setLoggerName("com.ecopizza.test.BootCheck");
        event.setLevel(level);
        event.setMessage(message);
        event.setTimeStamp(timestamp);
        return event;
    }

    private RecordedRequest captureRequest(HttpExchange exchange) throws IOException {
        byte[] bodyBytes = exchange.getRequestBody().readAllBytes();
        String body = new String(bodyBytes, StandardCharsets.UTF_8);
        RecordedRequest rec = new RecordedRequest(
                exchange.getRequestMethod(),
                exchange.getRequestURI().getPath(),
                exchange.getRequestHeaders().getFirst("apikey"),
                exchange.getRequestHeaders().getFirst("Authorization"),
                exchange.getRequestHeaders().getFirst("x-upsert"),
                exchange.getRequestHeaders().getFirst("Content-Type"),
                body
        );
        requests.add(rec);
        return rec;
    }

    private void respond(HttpExchange exchange, int status, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
