package com.ecopizza.identity.application.usecase.user;

import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.PasswordHasherPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class UsuarioSessionHandler {

    private final UsuarioRepositoryPort usuarioRepositoryPort;
    private final PasswordHasherPort passwordHasher;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;

    public UsuarioSessionHandler(UsuarioRepositoryPort usuarioRepositoryPort,
                                 PasswordHasherPort passwordHasher,
                                 TransactionPort transactionPort,
                                 CachePort cachePort) {
        this.usuarioRepositoryPort = usuarioRepositoryPort;
        this.passwordHasher = passwordHasher;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    public Optional<Usuario> obtenerPorEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        return transactionPort.executeReadOnly(() -> usuarioRepositoryPort.findByEmail(normalized));
    }

    public Optional<Usuario> obtenerPorId(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return cachePort.getOrCompute("users", id,
                () -> transactionPort.executeReadOnly(() -> usuarioRepositoryPort.findById(id)));
    }

    public List<Usuario> listarUsuarios() {
        return transactionPort.executeReadOnly(usuarioRepositoryPort::findAll);
    }

    public boolean estaActivo(Long id) {
        Optional<Usuario> usuarioOpt = obtenerPorId(id);
        return usuarioOpt.isPresent() && usuarioOpt.get().isActive();
    }

    public boolean existePorNombre(String nombre) {
        return transactionPort.executeReadOnly(() -> usuarioRepositoryPort.existsByName(nombre));
    }

    public boolean validarPassword(String rawPassword, String encodedPassword) {
        return passwordHasher.matches(rawPassword, encodedPassword);
    }

    public Usuario guardarDatosDeSesion(Long id, String refreshToken, LocalDateTime refreshTokenExpiry,
                                        boolean reiniciarIntentos) {
        Usuario saved = transactionPort.executeInTransaction(() -> {
            Usuario usuario = usuarioRepositoryPort.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
            usuario.applySessionData(refreshToken, refreshTokenExpiry, reiniciarIntentos);
            return usuarioRepositoryPort.saveAndFlush(usuario);
        });
        cachePort.evict("users", id);
        return saved;
    }

    public Usuario registrarIntentoFallido(Long id) {
        Usuario saved = transactionPort.executeInTransaction(() -> {
            Usuario usuario = usuarioRepositoryPort.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
            usuario.incrementLoginAttempts();
            return usuarioRepositoryPort.saveAndFlush(usuario);
        });
        cachePort.evict("users", id);
        return saved;
    }
}
