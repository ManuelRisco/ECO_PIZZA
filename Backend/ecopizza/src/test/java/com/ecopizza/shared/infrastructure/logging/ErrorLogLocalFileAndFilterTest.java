package com.ecopizza.shared.infrastructure.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.encoder.PatternLayoutEncoder;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.LoggingEvent;
import ch.qos.logback.classic.util.LogbackMDCAdapter;
import ch.qos.logback.core.rolling.RollingFileAppender;
import ch.qos.logback.core.rolling.TimeBasedRollingPolicy;
import ch.qos.logback.core.spi.FilterReply;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Tests Unitarios: AppErrorLogFilter y estructura local YYYY-MM/DD/errors.txt")
class ErrorLogLocalFileAndFilterTest {

    @Test
    @DisplayName("AppErrorLogFilter acepta ERROR global y WARN propio, pero rechaza ruido y recursión")
    void appErrorLogFilter_acceptsExpectedEventsAndRejectsNoise() {
        AppErrorLogFilter filter = new AppErrorLogFilter();
        filter.start();

        assertEquals(FilterReply.DENY, filter.decide(null));
        assertEquals(FilterReply.ACCEPT, filter.decide(event("org.springframework.web.DispatcherServlet", Level.ERROR, "error framework")));
        assertEquals(FilterReply.ACCEPT, filter.decide(event("com.ecopizza.shared.exception.GlobalExceptionHandler", Level.WARN, "warn app")));
        assertEquals(FilterReply.DENY, filter.decide(event("org.hibernate.orm.core", Level.WARN, "warn hibernate")));
        assertEquals(FilterReply.DENY, filter.decide(event("com.ecopizza.EcoPizzaApplication", Level.INFO, "info app")));
        assertEquals(FilterReply.DENY, filter.decide(event("com.ecopizza.shared.infrastructure.logging.SupabaseErrorLogSyncService", Level.ERROR, "loop")));
        assertEquals(FilterReply.DENY, filter.decide(event("com.ecopizza.shared.infrastructure.logging.SupabaseErrorLogAppender", Level.WARN, "loop")));
    }

    @Test
    @DisplayName("RollingFileAppender directo crea carpeta YYYY-MM/DD/errors.txt y guarda errores y warnings de negocio")
    void rollingFileAppender_writesMonthlyDailyTxtWithDirectWriteMode(@TempDir Path tempDir) throws IOException {
        LoggerContext context = new LoggerContext();
        context.setMDCAdapter(new LogbackMDCAdapter());
        context.start();
        String baseDir = tempDir.toAbsolutePath().toString().replace("\\", "/");

        RollingFileAppender<ILoggingEvent> fileAppender = new RollingFileAppender<>();
        fileAppender.setContext(context);
        fileAppender.setName("TEST_ERROR_FILE");

        AppErrorLogFilter filter = new AppErrorLogFilter();
        filter.setContext(context);
        filter.start();
        fileAppender.addFilter(filter);

        TimeBasedRollingPolicy<ILoggingEvent> rollingPolicy = new TimeBasedRollingPolicy<>();
        rollingPolicy.setContext(context);
        rollingPolicy.setParent(fileAppender);
        rollingPolicy.setFileNamePattern(baseDir + "/%d{yyyy-MM/dd, America/Lima}/errors.txt");
        rollingPolicy.start();

        PatternLayoutEncoder encoder = new PatternLayoutEncoder();
        encoder.setContext(context);
        encoder.setCharset(StandardCharsets.UTF_8);
        encoder.setPattern("%d{yyyy-MM-dd HH:mm:ss.SSS, America/Lima} [%-5level] [%thread] %logger{36} - %msg%n%ex{full}");
        encoder.start();

        fileAppender.setRollingPolicy(rollingPolicy);
        fileAppender.setEncoder(encoder);
        fileAppender.start();

        Logger root = context.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        root.setLevel(Level.INFO);
        root.addAppender(fileAppender);

        context.getLogger("com.ecopizza.test.SampleService").info("Info ignorado en archivo");
        context.getLogger("org.springframework.test.Noise").warn("Warn spring ignorado en archivo");
        context.getLogger("com.ecopizza.test.SampleService").warn("Warn negocio capturado en txt");
        context.getLogger("com.ecopizza.test.SampleService").error("Error critico capturado en txt",
                new IllegalStateException("fallo simulado"));

        context.stop();

        LocalDate limaToday = LocalDate.now(ZoneId.of("America/Lima"));
        Path expectedFile = tempDir
                .resolve(String.format("%04d-%02d", limaToday.getYear(), limaToday.getMonthValue()))
                .resolve(String.format("%02d", limaToday.getDayOfMonth()))
                .resolve("errors.txt");

        assertTrue(Files.exists(expectedFile),
                () -> "Debe crearse el archivo en " + expectedFile + ". Status: " + context.getStatusManager().getCopyOfStatusList());
        String content = Files.readString(expectedFile, StandardCharsets.UTF_8);
        String diag = "Content=[" + content + "] | Status=" + context.getStatusManager().getCopyOfStatusList();
        assertTrue(content.contains("Warn negocio capturado en txt"), diag);
        assertTrue(content.contains("Error critico capturado en txt"), diag);
        assertTrue(content.contains("java.lang.IllegalStateException: fallo simulado"), diag);
        assertFalse(content.contains("Info ignorado en archivo"), diag);
        assertFalse(content.contains("Warn spring ignorado en archivo"), diag);
    }

    private LoggingEvent event(String loggerName, Level level, String message) {
        LoggerContext context = new LoggerContext();
        LoggingEvent loggingEvent = new LoggingEvent();
        loggingEvent.setLoggerContext(context);
        loggingEvent.setLoggerName(loggerName);
        loggingEvent.setLevel(level);
        loggingEvent.setMessage(message);
        loggingEvent.setTimeStamp(System.currentTimeMillis());
        return loggingEvent;
    }
}
