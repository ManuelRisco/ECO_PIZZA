package com.ecopizza.identity.application.usecase.session;

import com.ecopizza.identity.application.dto.SessionLogDTO;
import com.ecopizza.identity.application.port.in.SessionLogUseCase;
import com.ecopizza.identity.domain.model.SessionLog;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.port.out.SessionLogRepositoryPort;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SessionLogServiceImpl implements SessionLogUseCase {

    private final SessionLogRepositoryPort sessionLogRepositoryPort;
    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final TransactionPort transactionPort;

    public SessionLogServiceImpl(SessionLogRepositoryPort sessionLogRepositoryPort,
                                 UsuarioRepositoryPort usuarioRepositoryPort,
                                 TransactionPort transactionPort) {
        this.sessionLogRepositoryPort = sessionLogRepositoryPort;
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.transactionPort = transactionPort;
    }

    @Override
    public SessionLog crearSesion(Integer userId, String sessionToken, String ipAddress, String userAgent) {
        SessionLog sessionLog = SessionLog.start(userId, sessionToken, ipAddress, userAgent);
        return transactionPort.executeInTransaction(() -> sessionLogRepositoryPort.save(sessionLog));
    }

    @Override
    public List<SessionLogDTO> toEnrichedDtos(List<SessionLog> sessions) {
        if (sessions == null || sessions.isEmpty()) {
            return new ArrayList<>();
        }
        return transactionPort.executeReadOnly(() -> {
            List<Long> userIds = sessions.stream()
                    .filter(s -> s.getUserId() != null)
                    .map(s -> s.getUserId().longValue())
                    .distinct()
                    .toList();

            Map<Long, Usuario> usersMap = new HashMap<>();
            if (!userIds.isEmpty()) {
                usuarioRepositoryPort.findAllById(userIds).forEach(u -> usersMap.put(u.getId(), u));
            }

            return sessions.stream().map(session -> {
                SessionLogDTO dto = new SessionLogDTO(session);
                if (session.getUserId() != null) {
                    Usuario u = usersMap.get(session.getUserId().longValue());
                    if (u != null) {
                        dto.setUserName(u.displayName());
                    }
                }
                return dto;
            }).toList();
        });
    }

    @Override
    public SessionLogDTO toEnrichedDto(SessionLog session) {
        return transactionPort.executeReadOnly(() -> {
            SessionLogDTO dto = new SessionLogDTO(session);
            if (session.getUserId() != null) {
                usuarioRepositoryPort.findById(session.getUserId().longValue())
                        .ifPresent(u -> dto.setUserName(u.displayName()));
            }
            return dto;
        });
    }

    @Override
    public void cerrarSesion(String sessionToken, SessionLog.LogoutReason reason) {
        transactionPort.executeInTransactionVoid(() ->
                sessionLogRepositoryPort.findBySessionToken(sessionToken).ifPresent(session -> {
                    session.endSession(reason);
                    sessionLogRepositoryPort.save(session);
                }));
    }

    @Override
    public void cerrarSesionesPorUsuario(Integer userId, SessionLog.LogoutReason reason) {
        transactionPort.executeInTransactionVoid(() -> {
            for (SessionLog session : sessionLogRepositoryPort.findByUserIdAndIsActiveTrue(userId)) {
                session.endSession(reason);
                sessionLogRepositoryPort.save(session);
            }
        });
    }

    @Override
    public List<SessionLog> listarSesionesActivas() {
        return transactionPort.executeReadOnly(sessionLogRepositoryPort::findTop100ByIsActiveTrueOrderByLoginTimeDesc);
    }

    @Override
    public List<SessionLog> listarSesionesPorUsuario(Integer userId) {
        return transactionPort.executeReadOnly(() -> sessionLogRepositoryPort.findByUserIdOrderByLoginTimeDesc(userId));
    }

    @Override
    public List<SessionLog> listarSesionesActivasPorUsuario(Integer userId) {
        return transactionPort.executeReadOnly(() -> sessionLogRepositoryPort.findByUserIdAndIsActiveTrue(userId));
    }

    @Override
    public Long contarSesionesActivasPorUsuario(Integer userId) {
        return transactionPort.executeReadOnly(() -> sessionLogRepositoryPort.countByUserIdAndIsActiveTrue(userId));
    }

    @Override
    public Optional<SessionLog> obtenerUltimaSesion(Integer userId) {
        return transactionPort.executeReadOnly(() -> sessionLogRepositoryPort.findFirstByUserIdOrderByLoginTimeDesc(userId));
    }

    @Override
    public List<SessionLog> listarSesionesPorIP(String ipAddress) {
        return transactionPort.executeReadOnly(() -> sessionLogRepositoryPort.findByIpAddress(ipAddress));
    }

    @Override
    public List<SessionLog> listarSesionesPorRango(LocalDateTime start, LocalDateTime end) {
        return transactionPort.executeReadOnly(() -> sessionLogRepositoryPort.findByLoginTimeBetween(start, end));
    }

    @Override
    public List<SessionLog> listarSesionesLargasActivas(int horasUmbral) {
        LocalDateTime thresholdTime = LocalDateTime.now().minusHours(horasUmbral);
        return transactionPort.executeReadOnly(() -> sessionLogRepositoryPort.findLongActiveSessions(thresholdTime));
    }

    @Override
    public void cerrarSesionesInactivas(int horasInactividad) {
        LocalDateTime thresholdTime = LocalDateTime.now().minusHours(horasInactividad);
        transactionPort.executeInTransactionVoid(() -> {
            for (SessionLog session : sessionLogRepositoryPort.findLongActiveSessions(thresholdTime)) {
                session.endSession(SessionLog.LogoutReason.TIMEOUT);
                sessionLogRepositoryPort.save(session);
            }
        });
    }

    @Override
    public Long contarSesionesPorUsuarioDesde(Integer userId, LocalDateTime since) {
        return transactionPort.executeReadOnly(() -> sessionLogRepositoryPort.countSessionsByUserSince(userId, since));
    }

    @Override
    public Optional<SessionLog> obtenerPorId(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return transactionPort.executeReadOnly(() -> sessionLogRepositoryPort.findById(id));
    }

    @Override
    public Optional<SessionLog> obtenerPorToken(String sessionToken) {
        return transactionPort.executeReadOnly(() -> sessionLogRepositoryPort.findBySessionToken(sessionToken));
    }
}
