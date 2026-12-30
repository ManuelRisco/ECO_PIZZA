package com.ecopizza.identity.application.usecase.audit;

import com.ecopizza.identity.application.dto.AuditLogDTO;
import com.ecopizza.identity.application.port.in.AuditLogUseCase;
import com.ecopizza.identity.domain.model.AuditLog;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.port.out.AuditLogRepositoryPort;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AuditLogServiceImpl implements AuditLogUseCase {

    private final AuditLogRepositoryPort auditLogRepositoryPort;
    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final TransactionPort transactionPort;

    public AuditLogServiceImpl(AuditLogRepositoryPort auditLogRepositoryPort,
                               UsuarioRepositoryPort usuarioRepositoryPort,
                               TransactionPort transactionPort) {
        this.auditLogRepositoryPort = auditLogRepositoryPort;
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.transactionPort = transactionPort;
    }

    @Override
    public AuditLog registrar(AuditLog auditLog) {
        if (auditLog == null) {
            throw new IllegalArgumentException("AuditLog no puede ser null");
        }
        return transactionPort.executeInTransaction(() -> {
            auditLog.setIpAddress(AuditLog.normalizeIp(auditLog.getIpAddress()));
            return auditLogRepositoryPort.save(auditLog);
        });
    }

    @Override
    public List<AuditLogDTO> toEnrichedDtos(List<AuditLog> logs) {
        if (logs == null || logs.isEmpty()) {
            return new ArrayList<>();
        }
        return transactionPort.executeReadOnly(() -> {
            List<Long> userIds = logs.stream()
                    .filter(l -> l.getUserId() != null)
                    .map(l -> l.getUserId().longValue())
                    .distinct()
                    .toList();

            Map<Long, Usuario> usersMap = new HashMap<>();
            if (!userIds.isEmpty()) {
                usuarioRepositoryPort.findAllById(userIds).forEach(u -> usersMap.put(u.getId(), u));
            }

            return logs.stream().map(log -> {
                AuditLogDTO dto = new AuditLogDTO(log);
                if (log.getUserId() != null) {
                    Usuario u = usersMap.get(log.getUserId().longValue());
                    if (u != null) {
                        dto.setUserName(u.displayName());
                    }
                }
                return dto;
            }).toList();
        });
    }

    @Override
    public AuditLogDTO toEnrichedDto(AuditLog log) {
        return transactionPort.executeReadOnly(() -> {
            AuditLogDTO dto = new AuditLogDTO(log);
            if (log.getUserId() != null) {
                usuarioRepositoryPort.findById(log.getUserId().longValue())
                        .ifPresent(u -> dto.setUserName(u.displayName()));
            }
            return dto;
        });
    }

    @Override
    public List<AuditLog> listarTodos() {
        return transactionPort.executeReadOnly(auditLogRepositoryPort::findTop100ByOrderByCreatedAtDesc);
    }

    @Override
    public List<AuditLog> listarRecientes() {
        return listarTodos();
    }

    @Override
    public List<AuditLog> listarRecientes(int horas) {
        LocalDateTime since = LocalDateTime.now().minusHours(horas);
        return transactionPort.executeReadOnly(() -> auditLogRepositoryPort.findRecentLogs(since));
    }

    @Override
    public List<AuditLog> listarPorUsuario(Integer userId) {
        return transactionPort.executeReadOnly(() -> auditLogRepositoryPort.findByUserId(userId));
    }

    @Override
    public List<AuditLog> listarPorUsuarioEnRango(Integer userId, LocalDateTime start, LocalDateTime end) {
        return transactionPort.executeReadOnly(
                () -> auditLogRepositoryPort.findByUserIdAndCreatedAtBetween(userId, start, end));
    }

    @Override
    public List<AuditLog> listarPorTipoAccion(AuditLog.ActionType actionType) {
        return transactionPort.executeReadOnly(() -> auditLogRepositoryPort.findByActionType(actionType));
    }

    @Override
    public List<AuditLog> listarPorEntidad(String entityType, Integer entityId) {
        return transactionPort.executeReadOnly(
                () -> auditLogRepositoryPort.findByEntityTypeAndEntityId(entityType, entityId));
    }

    @Override
    public List<AuditLog> listarIntentosLoginFallidos() {
        return transactionPort.executeReadOnly(() -> auditLogRepositoryPort.findByActionTypeAndStatusOrderByCreatedAtDesc(
                AuditLog.ActionType.FAILED_LOGIN, AuditLog.Status.FAILED));
    }

    @Override
    public Long contarIntentosLoginFallidos(Integer userId, int minutos) {
        LocalDateTime since = LocalDateTime.now().minusMinutes(minutos);
        return transactionPort.executeReadOnly(() -> auditLogRepositoryPort.countFailedLoginAttempts(userId, since));
    }

    @Override
    public List<AuditLog> listarPorIP(String ipAddress, LocalDateTime start, LocalDateTime end) {
        return transactionPort.executeReadOnly(
                () -> auditLogRepositoryPort.findByIpAddressAndCreatedAtBetween(ipAddress, start, end));
    }

    @Override
    public Optional<AuditLog> obtenerPorId(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return transactionPort.executeReadOnly(() -> auditLogRepositoryPort.findById(id));
    }

    @Override
    public void registrarLogin(Integer userId, String ipAddress, String userAgent) {
        registrar(AuditLog.builder()
                .userId(userId)
                .actionType(AuditLog.ActionType.LOGIN)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .description("Usuario inicio sesion exitosamente")
                .status(AuditLog.Status.SUCCESS)
                .build());
    }

    @Override
    public void registrarLoginFallido(String email, String ipAddress, String userAgent, String reason) {
        registrar(AuditLog.builder()
                .actionType(AuditLog.ActionType.FAILED_LOGIN)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .description("Intento de login fallido para: " + email + ". Razon: " + reason)
                .status(AuditLog.Status.FAILED)
                .build());
    }

    @Override
    public void registrarLogout(Integer userId, String ipAddress) {
        registrar(AuditLog.builder()
                .userId(userId)
                .actionType(AuditLog.ActionType.LOGOUT)
                .ipAddress(ipAddress)
                .description("Usuario cerro sesion")
                .status(AuditLog.Status.SUCCESS)
                .build());
    }

    @Override
    public void registrarCreacion(Integer userId, String entityType, Integer entityId, String description) {
        registrar(AuditLog.builder()
                .userId(userId)
                .actionType(AuditLog.ActionType.CREATE)
                .entityType(entityType)
                .entityId(entityId)
                .description(description)
                .status(AuditLog.Status.SUCCESS)
                .build());
    }

    @Override
    public void registrarActualizacion(Integer userId, String entityType, Integer entityId,
                                     String oldValues, String newValues, String description) {
        registrar(AuditLog.builder()
                .userId(userId)
                .actionType(AuditLog.ActionType.UPDATE)
                .entityType(entityType)
                .entityId(entityId)
                .oldValues(oldValues)
                .newValues(newValues)
                .description(description)
                .status(AuditLog.Status.SUCCESS)
                .build());
    }

    @Override
    public void registrarEliminacion(Integer userId, String entityType, Integer entityId, String description) {
        registrar(AuditLog.builder()
                .userId(userId)
                .actionType(AuditLog.ActionType.DELETE)
                .entityType(entityType)
                .entityId(entityId)
                .description(description)
                .status(AuditLog.Status.SUCCESS)
                .build());
    }
}
