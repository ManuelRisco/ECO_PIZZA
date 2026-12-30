package com.ecopizza.shared.infrastructure.logging;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Sincroniza los logs de error diarios (YYYY-MM/DD/errors.txt) hacia un bucket privado
 * en Supabase Storage cuando la aplicación corre en entornos efímeros como Render.
 */
@Component
@ConditionalOnProperty(name = "app.error-log.provider", havingValue = "supabase")
public class SupabaseErrorLogSyncService {

    private static final Logger log = LoggerFactory.getLogger(SupabaseErrorLogSyncService.class);
    private static final int MAX_PENDING_PER_DATE = 1000;
    private static final int MAX_DAILY_BYTES = 2 * 1024 * 1024;
    private static final int MAX_HYDRATED_DAYS = 2;
    private static final String RESTART_MARKER = "--- [Nueva instancia / reinicio del servidor] ---\n";
    private static final String TRUNCATED_PREFIX = "[... líneas anteriores recortadas por límite diario de 2 MB ...]\n";

    private final String supabaseUrl;
    private final String serviceKey;
    private final String bucket;
    private final long flushDelayMs;
    private final HttpClient httpClient;
    private final ScheduledExecutorService executor;

    private final ConcurrentHashMap<LocalDate, ConcurrentLinkedQueue<String>> pendingByDate = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<LocalDate, StringBuilder> hydratedDailyContent = new ConcurrentHashMap<>();
    private final AtomicBoolean flushScheduled = new AtomicBoolean(false);
    private final AtomicBoolean bucketReady = new AtomicBoolean(false);
    private final Object flushLock = new Object();
    private volatile boolean shuttingDown = false;

    @Autowired
    public SupabaseErrorLogSyncService(
            @Value("${app.storage.supabase.url:}") String supabaseUrl,
            @Value("${app.storage.supabase.service-key:}") String serviceKey,
            @Value("${app.error-log.supabase.bucket:ecopizza-logs}") String bucket,
            @Value("${app.error-log.supabase.flush-delay-ms:3000}") long flushDelayMs) {
        this(supabaseUrl, serviceKey, bucket, flushDelayMs,
                HttpClient.newBuilder()
                        .connectTimeout(Duration.ofSeconds(10))
                        .followRedirects(HttpClient.Redirect.NORMAL)
                        .build());
    }

    SupabaseErrorLogSyncService(
            String supabaseUrl,
            String serviceKey,
            String bucket,
            long flushDelayMs,
            HttpClient httpClient) {
        this.supabaseUrl = supabaseUrl != null ? supabaseUrl.trim() : "";
        this.serviceKey = serviceKey != null ? serviceKey.trim() : "";
        this.bucket = (bucket != null && !bucket.isBlank()) ? bucket.trim() : "ecopizza-logs";
        this.flushDelayMs = Math.max(50L, flushDelayMs);
        this.httpClient = httpClient;
        ThreadFactory threadFactory = runnable -> {
            Thread thread = new Thread(runnable, "supabase-error-log-sync");
            thread.setDaemon(true);
            return thread;
        };
        this.executor = Executors.newSingleThreadScheduledExecutor(threadFactory);
    }

    @PostConstruct
    public void init() {
        if (!isConfigured()) {
            log.warn("app.error-log.provider=supabase está activo, pero SUPABASE_URL o SUPABASE_SERVICE_ROLE_KEY no están configurados.");
            return;
        }
        SupabaseErrorLogAppender.attachSink(this::enqueue);
        log.info("Sincronización de logs de errores activa hacia bucket privado de Supabase '{}'.", bucket);
    }

    @PreDestroy
    public void shutdown() {
        shuttingDown = true;
        SupabaseErrorLogAppender.detachSink();
        try {
            Future<?> finalFlush = executor.submit(this::flushAllPending);
            finalFlush.get(5, TimeUnit.SECONDS);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (Exception ex) {
            log.warn("No se pudo completar el volcado final de logs hacia Supabase Storage: {}", ex.getMessage());
        } finally {
            executor.shutdownNow();
        }
    }

    void enqueue(LocalDate date, String formattedLine) {
        if (shuttingDown || date == null || formattedLine == null || formattedLine.isEmpty()) {
            return;
        }

        ConcurrentLinkedQueue<String> queue = pendingByDate.computeIfAbsent(date, ignored -> new ConcurrentLinkedQueue<>());
        queue.offer(formattedLine);
        while (queue.size() > MAX_PENDING_PER_DATE) {
            queue.poll();
        }

        if (flushScheduled.compareAndSet(false, true)) {
            try {
                executor.schedule(this::runScheduledFlush, flushDelayMs, TimeUnit.MILLISECONDS);
            } catch (RejectedExecutionException ex) {
                flushScheduled.set(false);
            }
        }
    }

    private void runScheduledFlush() {
        flushScheduled.set(false);
        flushAllPending();
    }

    void flushAllPending() {
        if (!isConfigured()) {
            pendingByDate.clear();
            return;
        }

        synchronized (flushLock) {
            List<LocalDate> dates = new ArrayList<>(pendingByDate.keySet());
            dates.sort(Comparator.naturalOrder());

            for (LocalDate date : dates) {
                ConcurrentLinkedQueue<String> queue = pendingByDate.get(date);
                if (queue == null) {
                    continue;
                }
                List<String> batch = drainQueue(queue);
                if (batch.isEmpty()) {
                    pendingByDate.remove(date, queue);
                    continue;
                }
                flushDate(date, batch);
            }
        }
    }

    static String buildObjectPath(LocalDate date) {
        return String.format("%04d-%02d/%02d/errors.txt",
                date.getYear(),
                date.getMonthValue(),
                date.getDayOfMonth());
    }

    private void flushDate(LocalDate date, List<String> batch) {
        if (!ensureBucketExists()) {
            return;
        }

        String objectPath = buildObjectPath(date);
        StringBuilder dailyBuilder = hydratedDailyContent.get(date);
        if (dailyBuilder == null) {
            FetchResult fetched = fetchExistingObject(objectPath);
            if (fetched.status == FetchStatus.ERROR) {
                return;
            }
            dailyBuilder = new StringBuilder();
            if (fetched.status == FetchStatus.FOUND && fetched.content != null && !fetched.content.isEmpty()) {
                dailyBuilder.append(fetched.content);
                if (!fetched.content.endsWith("\n")) {
                    dailyBuilder.append('\n');
                }
                dailyBuilder.append(RESTART_MARKER);
            }
            hydratedDailyContent.put(date, dailyBuilder);
            pruneHydratedCache();
        }

        for (String line : batch) {
            dailyBuilder.append(line);
            if (!line.endsWith("\n")) {
                dailyBuilder.append('\n');
            }
        }

        enforceMaxUtf8Size(dailyBuilder, MAX_DAILY_BYTES);
        uploadTextObject(objectPath, dailyBuilder.toString());
    }

    private boolean ensureBucketExists() {
        if (bucketReady.get()) {
            return true;
        }

        String createUrl = normalizedBaseUrl() + "/storage/v1/bucket";
        String jsonBody = String.format("{\"id\":\"%s\",\"name\":\"%s\",\"public\":false}",
                escapeJson(bucket), escapeJson(bucket));

        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(createUrl))
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(15))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody, StandardCharsets.UTF_8));
            applyAuthHeaders(builder);

            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int code = response.statusCode();
            if (code == 200 || code == 201 || code == 409 || isAlreadyExistsResponse(code, response.body())) {
                bucketReady.set(true);
                return true;
            }

            if (checkBucketMetadataExists()) {
                bucketReady.set(true);
                return true;
            }

            log.warn("No se pudo asegurar el bucket privado '{}' en Supabase Storage (HTTP {}): {}",
                    bucket, code, abbreviate(response.body()));
            return false;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        } catch (IOException ex) {
            log.warn("Error de conexión verificando bucket '{}' en Supabase Storage: {}", bucket, ex.getMessage());
            return false;
        }
    }

    private boolean checkBucketMetadataExists() throws IOException, InterruptedException {
        String getUrl = normalizedBaseUrl() + "/storage/v1/bucket/" + bucket;
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(getUrl))
                .timeout(Duration.ofSeconds(15))
                .GET();
        applyAuthHeaders(builder);

        HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return response.statusCode() == 200;
    }

    private FetchResult fetchExistingObject(String objectPath) {
        String targetUrl = normalizedBaseUrl() + "/storage/v1/object/authenticated/" + bucket + "/" + objectPath;
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(targetUrl))
                    .timeout(Duration.ofSeconds(15))
                    .GET();
            applyAuthHeaders(builder);

            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            int code = response.statusCode();
            if (code >= 200 && code < 300) {
                return new FetchResult(FetchStatus.FOUND, response.body());
            }
            if (code == 404 || isObjectNotFoundResponse(code, response.body())) {
                return new FetchResult(FetchStatus.NOT_FOUND, null);
            }
            log.warn("No se pudo leer log previo '{}' en Supabase Storage (HTTP {}): {}",
                    objectPath, code, abbreviate(response.body()));
            return new FetchResult(FetchStatus.ERROR, null);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return new FetchResult(FetchStatus.ERROR, null);
        } catch (IOException ex) {
            log.warn("Error de conexión consultando log previo '{}' en Supabase Storage: {}", objectPath, ex.getMessage());
            return new FetchResult(FetchStatus.ERROR, null);
        }
    }

    private void uploadTextObject(String objectPath, String textContent) {
        String targetUrl = normalizedBaseUrl() + "/storage/v1/object/" + bucket + "/" + objectPath;
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(targetUrl))
                    .header("Content-Type", "text/plain; charset=utf-8")
                    .header("x-upsert", "true")
                    .timeout(Duration.ofSeconds(20))
                    .POST(HttpRequest.BodyPublishers.ofString(textContent, StandardCharsets.UTF_8));
            applyAuthHeaders(builder);

            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Supabase Storage rechazó el log '{}' (HTTP {}): {}",
                        objectPath, response.statusCode(), abbreviate(response.body()));
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (IOException ex) {
            log.warn("Error de conexión subiendo log '{}' a Supabase Storage: {}", objectPath, ex.getMessage());
        }
    }

    private void applyAuthHeaders(HttpRequest.Builder builder) {
        builder.header("apikey", serviceKey);
        if (!serviceKey.startsWith("sb_secret_")) {
            builder.header("Authorization", "Bearer " + serviceKey);
        }
    }

    private void pruneHydratedCache() {
        if (hydratedDailyContent.size() <= MAX_HYDRATED_DAYS) {
            return;
        }
        List<LocalDate> sortedDates = new ArrayList<>(hydratedDailyContent.keySet());
        sortedDates.sort(Comparator.naturalOrder());
        int toRemove = sortedDates.size() - MAX_HYDRATED_DAYS;
        for (int i = 0; i < toRemove; i++) {
            hydratedDailyContent.remove(sortedDates.get(i));
        }
    }

    static void enforceMaxUtf8Size(StringBuilder builder, int maxBytes) {
        byte[] currentBytes = builder.toString().getBytes(StandardCharsets.UTF_8);
        if (currentBytes.length <= maxBytes) {
            return;
        }

        byte[] prefixBytes = TRUNCATED_PREFIX.getBytes(StandardCharsets.UTF_8);
        int allowedTailBytes = Math.max(0, maxBytes - prefixBytes.length);

        String original = builder.toString();
        String trimmed = original;
        int startIndex = 0;
        while (trimmed.getBytes(StandardCharsets.UTF_8).length > allowedTailBytes) {
            int nextNewline = original.indexOf('\n', startIndex);
            if (nextNewline < 0 || nextNewline + 1 >= original.length()) {
                trimmed = truncateTailToUtf8Bytes(original, allowedTailBytes);
                break;
            }
            startIndex = nextNewline + 1;
            trimmed = original.substring(startIndex);
        }

        builder.setLength(0);
        if (maxBytes > prefixBytes.length) {
            builder.append(TRUNCATED_PREFIX);
        }
        builder.append(trimmed);
    }

    private static String truncateTailToUtf8Bytes(String text, int maxBytes) {
        if (maxBytes <= 0 || text.isEmpty()) {
            return "";
        }
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        if (bytes.length <= maxBytes) {
            return text;
        }
        int offset = bytes.length - maxBytes;
        while (offset < bytes.length && (bytes[offset] & 0b1100_0000) == 0b1000_0000) {
            offset++;
        }
        return new String(bytes, offset, bytes.length - offset, StandardCharsets.UTF_8);
    }

    private static List<String> drainQueue(ConcurrentLinkedQueue<String> queue) {
        List<String> drained = new ArrayList<>();
        String item;
        while ((item = queue.poll()) != null) {
            drained.add(item);
        }
        return drained;
    }

    private static boolean isAlreadyExistsResponse(int statusCode, String body) {
        if (statusCode != 400 || body == null) {
            return false;
        }
        String lower = body.toLowerCase();
        return lower.contains("already exists") || lower.contains("duplicate");
    }

    private static boolean isObjectNotFoundResponse(int statusCode, String body) {
        if (statusCode != 400) {
            return false;
        }
        if (body == null || body.isBlank()) {
            return true;
        }
        String lower = body.toLowerCase();
        return lower.contains("not_found") || lower.contains("not found") || lower.contains("404");
    }

    private boolean isConfigured() {
        return !supabaseUrl.isBlank() && !serviceKey.isBlank();
    }

    private String normalizedBaseUrl() {
        return supabaseUrl.replaceAll("/+$", "");
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    private static String abbreviate(String value) {
        if (value == null) {
            return "";
        }
        String trimmed = value.trim();
        return trimmed.length() > 300 ? trimmed.substring(0, 300) + "..." : trimmed;
    }

    private enum FetchStatus {
        FOUND,
        NOT_FOUND,
        ERROR
    }

    private record FetchResult(FetchStatus status, String content) {
    }
}
