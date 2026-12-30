package com.ecopizza.identity.infrastructure.in.web;

import com.ecopizza.identity.application.dto.AuditLogDTO;
import com.ecopizza.identity.application.port.in.AuditLogUseCase;
import com.ecopizza.identity.domain.model.AuditLog;
import com.ecopizza.shared.api.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogController {

    private final AuditLogUseCase auditLogService;

    public AuditLogController(AuditLogUseCase auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> listarTodos() {
        List<AuditLog> logs = auditLogService.listarTodos();
        return ResponseEntity.ok(ApiResponse.success(auditLogService.toEnrichedDtos(logs)));
    }

    @GetMapping("/recientes")
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> listarRecientes(
            @RequestParam(value = "horas", defaultValue = "24") int horas) {
        List<AuditLog> logs = auditLogService.listarRecientes(horas);
        return ResponseEntity.ok(ApiResponse.success(auditLogService.toEnrichedDtos(logs)));
    }

    @GetMapping("/usuario/{userId}")
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> listarPorUsuario(@PathVariable("userId") Integer userId) {
        List<AuditLog> logs = auditLogService.listarPorUsuario(userId);
        return ResponseEntity.ok(ApiResponse.success(auditLogService.toEnrichedDtos(logs)));
    }

    @GetMapping("/usuario/{userId}/rango")
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> listarPorUsuarioEnRango(
            @PathVariable("userId") Integer userId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {

        List<AuditLog> logs = auditLogService.listarPorUsuarioEnRango(userId, start, end);
        return ResponseEntity.ok(ApiResponse.success(auditLogService.toEnrichedDtos(logs)));
    }

    @GetMapping("/tipo/{actionType}")
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> listarPorTipo(
            @PathVariable("actionType") AuditLog.ActionType actionType) {
        List<AuditLog> logs = auditLogService.listarPorTipoAccion(actionType);
        return ResponseEntity.ok(ApiResponse.success(auditLogService.toEnrichedDtos(logs)));
    }

    @GetMapping("/entidad/{entityType}/{entityId}")
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> listarPorEntidad(
            @PathVariable("entityType") String entityType,
            @PathVariable("entityId") Integer entityId) {

        List<AuditLog> logs = auditLogService.listarPorEntidad(entityType, entityId);
        return ResponseEntity.ok(ApiResponse.success(auditLogService.toEnrichedDtos(logs)));
    }

    @GetMapping("/logins-fallidos")
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> listarIntentosLoginFallidos() {
        List<AuditLog> logs = auditLogService.listarIntentosLoginFallidos();
        return ResponseEntity.ok(ApiResponse.success(auditLogService.toEnrichedDtos(logs)));
    }

    @GetMapping("/ip/{ipAddress}")
    public ResponseEntity<ApiResponse<List<AuditLogDTO>>> listarPorIP(
            @PathVariable("ipAddress") String ipAddress,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {

        List<AuditLog> logs = auditLogService.listarPorIP(ipAddress, start, end);
        return ResponseEntity.ok(ApiResponse.success(auditLogService.toEnrichedDtos(logs)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<AuditLogDTO>> obtenerPorId(@PathVariable("id") Long id) {
        Optional<AuditLog> log = auditLogService.obtenerPorId(id);
        return log.map(auditLog -> ResponseEntity.ok(ApiResponse.success(auditLogService.toEnrichedDto(auditLog))))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
