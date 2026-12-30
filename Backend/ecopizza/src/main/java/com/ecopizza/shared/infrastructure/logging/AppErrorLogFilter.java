package com.ecopizza.shared.infrastructure.logging;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.filter.Filter;
import ch.qos.logback.core.spi.FilterReply;

/**
 * Filtra eventos relevantes para el registro persistente de errores:
 * todos los ERROR de la JVM y los WARN emitidos por paquetes com.ecopizza.*
 * (excluyendo el propio sincronizador a Supabase para evitar recursión).
 */
public class AppErrorLogFilter extends Filter<ILoggingEvent> {

    private static final String APP_PACKAGE_PREFIX = "com.ecopizza.";
    private static final String SYNC_LOGGER_PREFIX = "com.ecopizza.shared.infrastructure.logging.SupabaseErrorLog";

    @Override
    public FilterReply decide(ILoggingEvent event) {
        if (event == null || event.getLevel() == null) {
            return FilterReply.DENY;
        }

        String loggerName = event.getLoggerName();
        if (loggerName != null && loggerName.startsWith(SYNC_LOGGER_PREFIX)) {
            return FilterReply.DENY;
        }

        Level level = event.getLevel();
        if (level.isGreaterOrEqual(Level.ERROR)) {
            return FilterReply.ACCEPT;
        }

        if (level.equals(Level.WARN) && loggerName != null && loggerName.startsWith(APP_PACKAGE_PREFIX)) {
            return FilterReply.ACCEPT;
        }

        return FilterReply.DENY;
    }
}
