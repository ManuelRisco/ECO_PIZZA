package com.ecopizza.shared.infrastructure.logging;

import ch.qos.logback.classic.PatternLayout;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.AppenderBase;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;

/**
 * Appender de Logback que reenvía eventos de error formateados hacia
 * {@link SupabaseErrorLogSyncService} cuando {@code provider=supabase}.
 * Mantiene un buffer acotado previo al arranque del contexto Spring.
 */
public class SupabaseErrorLogAppender extends AppenderBase<ILoggingEvent> {

    private static final ZoneId LIMA_ZONE = ZoneId.of("America/Lima");
    private static final int MAX_EARLY_BUFFER_SIZE = 200;
    private static final String DEFAULT_PATTERN =
            "%d{yyyy-MM-dd HH:mm:ss.SSS, America/Lima} [%-5level] [%thread] %logger{36} - %msg%n%ex{full}";

    private static final AtomicReference<BiConsumer<LocalDate, String>> SINK = new AtomicReference<>();
    private static final ConcurrentLinkedQueue<PendingEntry> EARLY_BUFFER = new ConcurrentLinkedQueue<>();

    private String provider = "local";
    private String pattern = DEFAULT_PATTERN;
    private PatternLayout layout;

    private record PendingEntry(LocalDate date, String formattedLine) {
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getPattern() {
        return pattern;
    }

    public void setPattern(String pattern) {
        this.pattern = pattern;
    }

    @Override
    public void start() {
        PatternLayout patternLayout = new PatternLayout();
        patternLayout.setContext(getContext());
        patternLayout.setPattern(pattern != null && !pattern.isBlank() ? pattern : DEFAULT_PATTERN);
        patternLayout.start();
        this.layout = patternLayout;
        super.start();
    }

    @Override
    public void stop() {
        super.stop();
        if (layout != null && layout.isStarted()) {
            layout.stop();
        }
    }

    @Override
    protected void append(ILoggingEvent event) {
        if (!isStarted() || event == null || !"supabase".equalsIgnoreCase(safeTrim(provider))) {
            return;
        }
        if (layout == null || !layout.isStarted()) {
            return;
        }

        String formatted = layout.doLayout(event);
        if (formatted == null || formatted.isEmpty()) {
            return;
        }

        LocalDate eventDate = Instant.ofEpochMilli(event.getTimeStamp())
                .atZone(LIMA_ZONE)
                .toLocalDate();

        BiConsumer<LocalDate, String> sink = SINK.get();
        if (sink != null) {
            sink.accept(eventDate, formatted);
            return;
        }

        EARLY_BUFFER.offer(new PendingEntry(eventDate, formatted));
        while (EARLY_BUFFER.size() > MAX_EARLY_BUFFER_SIZE) {
            EARLY_BUFFER.poll();
        }

        // Si el sink se adjuntó concurrentemente mientras encolábamos, drenar de inmediato.
        BiConsumer<LocalDate, String> lateSink = SINK.get();
        if (lateSink != null) {
            drainBufferTo(lateSink);
        }
    }

    /**
     * Conecta el consumidor encargado de subir los logs a Supabase Storage y drena el buffer inicial.
     */
    public static void attachSink(BiConsumer<LocalDate, String> sink) {
        SINK.set(sink);
        if (sink != null) {
            drainBufferTo(sink);
        }
    }

    /**
     * Desconecta el consumidor activo al apagar el contexto Spring.
     */
    public static void detachSink() {
        SINK.set(null);
    }

    static void resetForTests() {
        SINK.set(null);
        EARLY_BUFFER.clear();
    }

    private static void drainBufferTo(BiConsumer<LocalDate, String> sink) {
        PendingEntry entry;
        while ((entry = EARLY_BUFFER.poll()) != null) {
            sink.accept(entry.date(), entry.formattedLine());
        }
    }

    private static String safeTrim(String value) {
        return value == null ? "" : value.trim();
    }
}
