package com.ecopizza.identity.application.port.in;

import com.ecopizza.identity.domain.model.Usuario;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface UsuarioManagementUseCase {

    String registrarUsuario(Usuario usuario);

    String registrarCliente(String email, String password, String name, String phone);

    String registrarAdministrador(String email, String password, String name);

    Optional<Usuario> obtenerPorEmail(String email);

    Usuario guardarDatosDeSesion(Long id, String refreshToken, LocalDateTime refreshTokenExpiry, boolean reiniciarIntentos);

    Usuario registrarIntentoFallido(Long id);

    boolean validarPassword(String rawPassword, String encodedPassword);

    Optional<Usuario> obtenerPorId(Long id);

    List<Usuario> listarUsuarios();

    Usuario actualizarUsuario(Long id, Usuario usuarioActualizado);

    Usuario actualizarPerfil(Long id, String name, String email, String phone);

    Usuario actualizarPerfil(Long id, String name, String email, String phone, String dni, Boolean ageVerified);

    boolean eliminarUsuario(Long id);

    boolean inactivarUsuario(Long id);

    boolean reactivarUsuario(Long id);

    boolean estaActivo(Long id);

    boolean cambiarPassword(Long id, String nuevaPassword);

    boolean cambiarPassword(Long id, String currentPassword, String nuevaPassword, boolean skipCurrentPasswordCheck);

    boolean existePorNombre(String nombre);
}
