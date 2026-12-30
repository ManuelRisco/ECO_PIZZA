package com.ecopizza.identity.infrastructure.in.web;

import com.ecopizza.identity.application.dto.SessionLogDTO;
import com.ecopizza.identity.application.port.in.SessionLogUseCase;
import com.ecopizza.identity.domain.model.SessionLog;
import com.ecopizza.shared.api.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/sessions")
public class SessionLogController {

    private static final String MSG_KEY = "message";

    private final SessionLogUseCase sessionLogService;

    public SessionLogController(SessionLogUseCase sessionLogService) {
        this.sessionLogService = sessionLogService;
    }

    @GetMapping("/activas")
    public ResponseEntity<ApiResponse<List<SessionLogDTO>>> listarSesionesActivas() {
        List<SessionLog> sessions = sessionLogService.listarSesionesActivas();
        return ResponseEntity.ok(ApiResponse.success(sessionLogService.toEnrichedDtos(sessions)));
    }

    @GetMapping("/usuario/{userId}")
    public ResponseEntity<ApiResponse<List<SessionLogDTO>>> listarPorUsuario(@PathVariable("userId") Integer userId) {
        List<SessionLog> sessions = sessionLogService.listarSesionesPorUsuario(userId);
        return ResponseEntity.ok(ApiResponse.success(sessionLogService.toEnrichedDtos(sessions)));
    }

    @GetMapping("/usuario/{userId}/activas")
    public ResponseEntity<ApiResponse<List<SessionLogDTO>>> listarActivasPorUsuario(@PathVariable("userId") Integer userId) {
        List<SessionLog> sessions = sessionLogService.listarSesionesActivasPorUsuario(userId);
        return ResponseEntity.ok(ApiResponse.success(sessionLogService.toEnrichedDtos(sessions)));
    }

    @GetMapping("/usuario/{userId}/count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> contarSesionesActivas(@PathVariable("userId") Integer userId) {
        Long count = sessionLogService.contarSesionesActivasPorUsuario(userId);
        return ResponseEntity.ok(ApiResponse.success(Map.of("count", count)));
    }

    @GetMapping("/usuario/{userId}/ultima")
    public ResponseEntity<ApiResponse<SessionLogDTO>> obtenerUltimaSesion(@PathVariable("userId") Integer userId) {
        Optional<SessionLog> session = sessionLogService.obtenerUltimaSesion(userId);
        return session.map(s -> ResponseEntity.ok(ApiResponse.success(sessionLogService.toEnrichedDto(s))))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/ip/{ipAddress}")
    public ResponseEntity<ApiResponse<List<SessionLogDTO>>> listarPorIP(@PathVariable("ipAddress") String ipAddress) {
        List<SessionLog> sessions = sessionLogService.listarSesionesPorIP(ipAddress);
        return ResponseEntity.ok(ApiResponse.success(sessionLogService.toEnrichedDtos(sessions)));
    }

    @GetMapping("/rango")
    public ResponseEntity<ApiResponse<List<SessionLogDTO>>> listarPorRango(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {

        List<SessionLog> sessions = sessionLogService.listarSesionesPorRango(start, end);
        return ResponseEntity.ok(ApiResponse.success(sessionLogService.toEnrichedDtos(sessions)));
    }

    @GetMapping("/largas")
    public ResponseEntity<ApiResponse<List<SessionLogDTO>>> listarSesionesLargas(@RequestParam(value = "horas", defaultValue = "12") int horas) {
        List<SessionLog> sessions = sessionLogService.listarSesionesLargasActivas(horas);
        return ResponseEntity.ok(ApiResponse.success(sessionLogService.toEnrichedDtos(sessions)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<SessionLogDTO>> obtenerPorId(@PathVariable("id") Long id) {
        Optional<SessionLog> session = sessionLogService.obtenerPorId(id);
        return session.map(s -> ResponseEntity.ok(ApiResponse.success(sessionLogService.toEnrichedDto(s))))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/cerrar/{sessionToken}")
    public ResponseEntity<Object> cerrarSesion(
            @PathVariable("sessionToken") String sessionToken,
            @RequestParam(value = "reason", required = false) String reason) {

        SessionLog.LogoutReason logoutReason = SessionLog.LogoutReason.MANUAL;
        if (reason != null) {
            try {
                if (reason.equals("CLOSED_BY_ADMIN")) {
                    logoutReason = SessionLog.LogoutReason.FORCED;
                } else {
                    logoutReason = SessionLog.LogoutReason.valueOf(reason.toUpperCase());
                }
            } catch (IllegalArgumentException e) {
                // Ignore and use default
            }
        }

        sessionLogService.cerrarSesion(sessionToken, logoutReason);
        return ResponseEntity.ok().body(Map.of(MSG_KEY, "Sesi\u00f3n cerrada correctamente"));
    }

    @PostMapping("/cerrar-usuario/{userId}")
    public ResponseEntity<Object> cerrarSesionesPorUsuario(
            @PathVariable("userId") Integer userId,
            @RequestParam(value = "reason", required = false) String reason) {

        SessionLog.LogoutReason logoutReason = SessionLog.LogoutReason.FORCED;
        if (reason != null) {
            try {
                if (!reason.equals("CLOSED_BY_ADMIN")) {
                    logoutReason = SessionLog.LogoutReason.valueOf(reason.toUpperCase());
                }
            } catch (IllegalArgumentException e) {
                // Ignore and use default
            }
        }

        sessionLogService.cerrarSesionesPorUsuario(userId, logoutReason);
        return ResponseEntity.ok().body(Map.of(MSG_KEY, "Sesiones cerradas correctamente"));
    }

    @PostMapping("/limpiar-inactivas")
    public ResponseEntity<Object> limpiarSesionesInactivas(@RequestParam(value = "horas", defaultValue = "24") int horas) {
        sessionLogService.cerrarSesionesInactivas(horas);
        return ResponseEntity.ok().body(Map.of(MSG_KEY, "Sesiones inactivas cerradas correctamente"));
    }
}
