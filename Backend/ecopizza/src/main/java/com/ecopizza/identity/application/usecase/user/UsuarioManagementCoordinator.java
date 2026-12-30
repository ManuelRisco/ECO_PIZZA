package com.ecopizza.identity.application.usecase.user;

import com.ecopizza.identity.application.port.in.UsuarioManagementUseCase;
import com.ecopizza.identity.domain.model.Usuario;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class UsuarioManagementCoordinator implements UsuarioManagementUseCase {

    private final RegisterUsuarioHandler registerHandler;
    private final UpdateUsuarioHandler updateHandler;
    private final UsuarioSessionHandler sessionHandler;

    public UsuarioManagementCoordinator(RegisterUsuarioHandler registerHandler,
                                        UpdateUsuarioHandler updateHandler,
                                        UsuarioSessionHandler sessionHandler) {
        this.registerHandler = registerHandler;
        this.updateHandler = updateHandler;
        this.sessionHandler = sessionHandler;
    }

    @Override
    public String registrarUsuario(Usuario usuario) {
        return registerHandler.registrarUsuario(usuario);
    }

    @Override
    public String registrarCliente(String email, String password, String name, String phone) {
        return registerHandler.registrarCliente(email, password, name, phone);
    }

    @Override
    public String registrarAdministrador(String email, String password, String name) {
        return registerHandler.registrarAdministrador(email, password, name);
    }

    @Override
    public Optional<Usuario> obtenerPorEmail(String email) {
        return sessionHandler.obtenerPorEmail(email);
    }

    @Override
    public Usuario guardarDatosDeSesion(Long id, String refreshToken, LocalDateTime refreshTokenExpiry, boolean reiniciarIntentos) {
        return sessionHandler.guardarDatosDeSesion(id, refreshToken, refreshTokenExpiry, reiniciarIntentos);
    }

    @Override
    public Usuario registrarIntentoFallido(Long id) {
        return sessionHandler.registrarIntentoFallido(id);
    }

    @Override
    public boolean validarPassword(String rawPassword, String encodedPassword) {
        return sessionHandler.validarPassword(rawPassword, encodedPassword);
    }

    @Override
    public Optional<Usuario> obtenerPorId(Long id) {
        return sessionHandler.obtenerPorId(id);
    }

    @Override
    public List<Usuario> listarUsuarios() {
        return sessionHandler.listarUsuarios();
    }

    @Override
    public Usuario actualizarUsuario(Long id, Usuario usuarioActualizado) {
        return updateHandler.actualizarUsuario(id, usuarioActualizado);
    }

    @Override
    public Usuario actualizarPerfil(Long id, String name, String email, String phone) {
        return updateHandler.actualizarPerfil(id, name, email, phone);
    }

    @Override
    public Usuario actualizarPerfil(Long id, String name, String email, String phone, String dni, Boolean ageVerified) {
        return updateHandler.actualizarPerfil(id, name, email, phone, dni, ageVerified);
    }

    @Override
    public boolean eliminarUsuario(Long id) {
        return updateHandler.eliminarUsuario(id);
    }

    @Override
    public boolean inactivarUsuario(Long id) {
        return updateHandler.inactivarUsuario(id);
    }

    @Override
    public boolean reactivarUsuario(Long id) {
        return updateHandler.reactivarUsuario(id);
    }

    @Override
    public boolean estaActivo(Long id) {
        return sessionHandler.estaActivo(id);
    }

    @Override
    public boolean cambiarPassword(Long id, String nuevaPassword) {
        return updateHandler.cambiarPassword(id, nuevaPassword);
    }

    @Override
    public boolean cambiarPassword(Long id, String currentPassword, String nuevaPassword, boolean skipCurrentPasswordCheck) {
        return updateHandler.cambiarPassword(id, currentPassword, nuevaPassword, skipCurrentPasswordCheck);
    }

    @Override
    public boolean existePorNombre(String nombre) {
        return sessionHandler.existePorNombre(nombre);
    }
}
