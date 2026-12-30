package com.ecopizza.identity.application.port.in;

import com.ecopizza.identity.application.dto.SessionLogDTO;
import com.ecopizza.identity.domain.model.SessionLog;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface SessionLogUseCase {

    SessionLog crearSesion(Integer userId, String sessionToken, String ipAddress, String userAgent);

    List<SessionLogDTO> toEnrichedDtos(List<SessionLog> sessions);

    SessionLogDTO toEnrichedDto(SessionLog session);

    void cerrarSesion(String sessionToken, SessionLog.LogoutReason reason);

    void cerrarSesionesPorUsuario(Integer userId, SessionLog.LogoutReason reason);

    List<SessionLog> listarSesionesActivas();

    List<SessionLog> listarSesionesPorUsuario(Integer userId);

    List<SessionLog> listarSesionesActivasPorUsuario(Integer userId);

    Long contarSesionesActivasPorUsuario(Integer userId);

    Optional<SessionLog> obtenerUltimaSesion(Integer userId);

    List<SessionLog> listarSesionesPorIP(String ipAddress);

    List<SessionLog> listarSesionesPorRango(LocalDateTime start, LocalDateTime end);

    List<SessionLog> listarSesionesLargasActivas(int horasUmbral);

    void cerrarSesionesInactivas(int horasInactividad);

    Long contarSesionesPorUsuarioDesde(Integer userId, LocalDateTime since);

    Optional<SessionLog> obtenerPorId(Long id);

    Optional<SessionLog> obtenerPorToken(String sessionToken);
}
