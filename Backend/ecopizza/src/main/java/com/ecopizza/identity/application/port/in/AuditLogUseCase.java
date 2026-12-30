package com.ecopizza.identity.application.port.in;

import com.ecopizza.identity.application.dto.AuditLogDTO;
import com.ecopizza.identity.domain.model.AuditLog;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AuditLogUseCase {

    AuditLog registrar(AuditLog auditLog);

    List<AuditLogDTO> toEnrichedDtos(List<AuditLog> logs);

    AuditLogDTO toEnrichedDto(AuditLog log);

    List<AuditLog> listarTodos();

    List<AuditLog> listarRecientes();

    List<AuditLog> listarRecientes(int horas);

    List<AuditLog> listarPorUsuario(Integer userId);

    List<AuditLog> listarPorUsuarioEnRango(Integer userId, LocalDateTime start, LocalDateTime end);

    List<AuditLog> listarPorTipoAccion(AuditLog.ActionType actionType);

    List<AuditLog> listarPorEntidad(String entityType, Integer entityId);

    List<AuditLog> listarIntentosLoginFallidos();

    Long contarIntentosLoginFallidos(Integer userId, int minutos);

    List<AuditLog> listarPorIP(String ipAddress, LocalDateTime start, LocalDateTime end);

    Optional<AuditLog> obtenerPorId(Long id);

    void registrarLogin(Integer userId, String ipAddress, String userAgent);

    void registrarLoginFallido(String email, String ipAddress, String userAgent, String reason);

    void registrarLogout(Integer userId, String ipAddress);

    void registrarCreacion(Integer userId, String entityType, Integer entityId, String description);

    void registrarActualizacion(Integer userId, String entityType, Integer entityId,
                              String oldValues, String newValues, String description);

    void registrarEliminacion(Integer userId, String entityType, Integer entityId, String description);
}
