package com.ecopizza.shared.exception;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.ecopizza.shared.api.ApiResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Tests Unitarios: GlobalExceptionHandler y registro de errores")
class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private Logger handlerLogger;
    private ListAppender<ILoggingEvent> logAppender;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        handlerLogger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
        logAppender = new ListAppender<>();
        logAppender.start();
        handlerLogger.addAppender(logAppender);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
        if (handlerLogger != null && logAppender != null) {
            handlerLogger.detachAppender(logAppender);
            logAppender.stop();
        }
    }

    @Test
    @DisplayName("Mapea SQLState PostgreSQL (23505, 23503, 23502, 23514) a 409 Conflict y registra WARN")
    void handleDataIntegrityViolationException_mapsPostgresSqlStatesAndLogsWarn() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/categorias");
        request.addHeader("X-Forwarded-For", "198.51.100.10, 10.0.0.1");

        ResponseEntity<ApiResponse<Void>> duplicateResp = handler.handleDataIntegrityViolationException(
                new DataIntegrityViolationException("dup", new SQLException("duplicate key value violates unique constraint", "23505", 0)),
                request
        );
        assertEquals(HttpStatus.CONFLICT, duplicateResp.getStatusCode());
        assertNotNull(duplicateResp.getBody());
        assertTrue(duplicateResp.getBody().getMessage().contains("dato duplicado"));

        ResponseEntity<ApiResponse<Void>> fkDeleteResp = handler.handleDataIntegrityViolationException(
                new DataIntegrityViolationException("fk", new SQLException("update or delete on table pizzas violates foreign key constraint", "23503", 0)),
                request
        );
        assertEquals(HttpStatus.CONFLICT, fkDeleteResp.getStatusCode());
        assertTrue(fkDeleteResp.getBody().getMessage().contains("elementos asociados"));

        ResponseEntity<ApiResponse<Void>> notNullResp = handler.handleDataIntegrityViolationException(
                new DataIntegrityViolationException("nn", new SQLException("null value in column nombre violates not-null constraint", "23502", 0)),
                request
        );
        assertEquals(HttpStatus.CONFLICT, notNullResp.getStatusCode());
        assertTrue(notNullResp.getBody().getMessage().contains("dato obligatorio"));

        ResponseEntity<ApiResponse<Void>> checkResp = handler.handleDataIntegrityViolationException(
                new DataIntegrityViolationException("chk", new SQLException("new row violates check constraint", "23514", 0)),
                request
        );
        assertEquals(HttpStatus.CONFLICT, checkResp.getStatusCode());
        assertTrue(checkResp.getBody().getMessage().contains("reglas de validación"));

        List<ILoggingEvent> logs = logAppender.list;
        assertEquals(4, logs.size());
        assertTrue(logs.stream().allMatch(e -> e.getLevel() == Level.WARN));
        assertTrue(logs.get(0).getFormattedMessage().contains("[HTTP 409] POST /api/categorias"));
        assertTrue(logs.get(0).getFormattedMessage().contains("ip=198.51.100.10"));
        assertTrue(logs.get(0).getFormattedMessage().contains("sqlState=23505"));
    }

    @Test
    @DisplayName("Registra WARN con usuario e IP en errores 4xx sin stack trace ERROR")
    void handle4xxExceptions_logWarnWithUserAndRequestContext() {
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken("admin@ecopizza.pe", null, List.of());
        auth.setDetails(7L);
        SecurityContextHolder.getContext().setAuthentication(auth);

        MockHttpServletRequest request = new MockHttpServletRequest("DELETE", "/api/pizzas/99");
        request.setRemoteAddr("203.0.113.5");

        assertEquals(HttpStatus.NOT_FOUND, handler.handleResourceNotFoundException(new ResourceNotFoundException("Pizza no encontrada"), request).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, handler.handleBadRequestException(new BadRequestException("Solicitud inválida"), request).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, handler.handleAccessDeniedException(new AccessDeniedException("Sin permiso"), request).getStatusCode());
        assertEquals(HttpStatus.UNAUTHORIZED, handler.handleAuthenticationException(new BadCredentialsException("Token expirado"), request).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, handler.handleFileUploadException(new FileUploadException("Formato no permitido"), request).getStatusCode());

        List<ILoggingEvent> logs = logAppender.list;
        assertEquals(5, logs.size());
        assertTrue(logs.stream().allMatch(e -> e.getLevel() == Level.WARN));
        assertTrue(logs.get(0).getFormattedMessage().contains("user=admin@ecopizza.pe(id=7)"));
        assertTrue(logs.get(0).getFormattedMessage().contains("ip=203.0.113.5"));
        assertTrue(logs.get(0).getFormattedMessage().contains("[HTTP 404] DELETE /api/pizzas/99"));
    }

    @Test
    @DisplayName("Registra ERROR con stack trace en errores 5xx e ignora broken pipe")
    void handle5xxExceptions_logErrorWithStackTrace() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/pedidos/checkout");
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, handler.handleNullPointerException(new NullPointerException("nulo"), request).getStatusCode());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, handler.handleDataAccessException(new DataAccessResourceFailureException("db caída"), request).getStatusCode());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, handler.handleIOException(new IOException("Fallo disco"), request, response).getStatusCode());
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, handler.handleGlobalException(new RuntimeException("error inesperado"), request, response).getStatusCode());

        List<ILoggingEvent> errorLogs = logAppender.list.stream()
                .filter(e -> e.getLevel() == Level.ERROR)
                .toList();
        assertEquals(4, errorLogs.size());
        assertTrue(errorLogs.stream().allMatch(e -> e.getThrowableProxy() != null));
        assertTrue(errorLogs.get(0).getFormattedMessage().contains("[HTTP 500] POST /api/pedidos/checkout"));

        assertNull(handler.handleIOException(new IOException("Broken pipe"), request, response));
        assertEquals(4, logAppender.list.stream().filter(e -> e.getLevel() == Level.ERROR).count());
    }
}
