package com.ecopizza.identity.application.service;

import com.ecopizza.identity.application.port.in.AuditLogUseCase;
import com.ecopizza.identity.application.usecase.audit.AuditLogServiceImpl;
import com.ecopizza.identity.domain.model.AuditLog;
import com.ecopizza.identity.domain.port.out.AuditLogRepositoryPort;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.shared.DirectTransactionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("Adicional.1: Auditor\u00eda y Seguridad - Pruebas TDD")
class AuditLogServiceTest {

    @Mock
    private AuditLogRepositoryPort auditLogRepository;

    @Mock
    private UsuarioRepositoryPort usuarioRepository;

    private AuditLogUseCase auditLogService;

    private AuditLog log;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        auditLogService = new AuditLogServiceImpl(auditLogRepository, usuarioRepository, new DirectTransactionPort());
        log = new AuditLog();
        log.setId(1L);
        log.setUserId(1);
        log.setActionType(AuditLog.ActionType.LOGIN);
    }

    @Test
    @DisplayName("Adicional.2: Listar logs de auditor\u00eda")
    void testListarLogs() {
        List<AuditLog> list = new ArrayList<>();
        list.add(log);
        when(auditLogRepository.findTop100ByOrderByCreatedAtDesc()).thenReturn(list);

        List<AuditLog> resultado = auditLogService.listarTodos();

        assertEquals(1, resultado.size());
        verify(auditLogRepository, times(1)).findTop100ByOrderByCreatedAtDesc();
    }

    @Test
    @DisplayName("Adicional.3: Registrar log")
    void testRegistrarLog() {
        when(auditLogRepository.save(any(AuditLog.class))).thenReturn(log);
        AuditLog resultado = auditLogService.registrar(log);
        assertNotNull(resultado);
        verify(auditLogRepository, times(1)).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Adicional.4: Obtener por ID")
    void testObtenerPorId() {
        when(auditLogRepository.findById(1L)).thenReturn(Optional.of(log));
        Optional<AuditLog> result = auditLogService.obtenerPorId(1L);
        assertTrue(result.isPresent());
        verify(auditLogRepository, times(1)).findById(1L);
    }

    @Test
    @DisplayName("Adicional.5: Listar por Usuario")
    void testListarPorUsuario() {
        List<AuditLog> list = new ArrayList<>();
        list.add(log);
        when(auditLogRepository.findByUserId(1)).thenReturn(list);
        List<AuditLog> result = auditLogService.listarPorUsuario(1);
        assertEquals(1, result.size());
        verify(auditLogRepository, times(1)).findByUserId(1);
    }
}
