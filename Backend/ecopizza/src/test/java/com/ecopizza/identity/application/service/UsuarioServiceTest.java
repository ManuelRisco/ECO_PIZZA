package com.ecopizza.identity.application.service;

import com.ecopizza.identity.application.port.in.UsuarioManagementUseCase;
import com.ecopizza.identity.application.usecase.user.RegisterUsuarioHandler;
import com.ecopizza.identity.application.usecase.user.UpdateUsuarioHandler;
import com.ecopizza.identity.application.usecase.user.UsuarioManagementCoordinator;
import com.ecopizza.identity.application.usecase.user.UsuarioSessionHandler;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.shared.DirectTransactionPort;
import com.ecopizza.shared.FakePasswordHasherPort;
import com.ecopizza.shared.NoOpCachePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@DisplayName("CU01/CU04/CU11: Gesti\u00f3n de Usuarios - Pruebas TDD")
class UsuarioServiceTest {

    @Mock
    private UsuarioRepositoryPort usuarioRepository;

    private UsuarioManagementUseCase usuarioService;

    private Usuario usuarioTest;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        DirectTransactionPort tx = new DirectTransactionPort();
        FakePasswordHasherPort hasher = new FakePasswordHasherPort();
        NoOpCachePort cache = new NoOpCachePort();

        RegisterUsuarioHandler registerHandler = new RegisterUsuarioHandler(usuarioRepository, hasher, tx);
        UpdateUsuarioHandler updateHandler = new UpdateUsuarioHandler(usuarioRepository, hasher, tx, cache);
        UsuarioSessionHandler sessionHandler = new UsuarioSessionHandler(usuarioRepository, hasher, tx, cache);
        usuarioService = new UsuarioManagementCoordinator(registerHandler, updateHandler, sessionHandler);

        usuarioTest = new Usuario();
        usuarioTest.setId(1L);
        usuarioTest.setName("Juan Perez");
        usuarioTest.setEmail("juan@example.com");
        usuarioTest.setPhone("1234567890");
        usuarioTest.setPasswordHash("password123");
        usuarioTest.setRole(Usuario.Role.CUSTOMER);
        usuarioTest.setCreatedAt(LocalDateTime.now());
    }

    @Test
    @DisplayName("CU01 - Flujo Principal: Registro exitoso [RF01]")
    void testCrearUsuarioExitoso() {
        when(usuarioRepository.existsByEmail(anyString())).thenReturn(false);
        when(usuarioRepository.existsByName(anyString())).thenReturn(false);
        when(usuarioRepository.saveAndFlush(any(Usuario.class))).thenReturn(usuarioTest);

        String resultado = usuarioService.registrarUsuario(usuarioTest);

        assertEquals("\u00a1Acabas de registrarte con \u00e9xito!", resultado);
        verify(usuarioRepository, times(1)).saveAndFlush(usuarioTest);
    }

    @Test
    @DisplayName("CU01 - A1: Error por campos incompletos (Contrase\u00f1a muy corta)")
    void testRegistroCamposIncompletos() {
        usuarioTest.setPasswordHash("123");
        String resultado = usuarioService.registrarUsuario(usuarioTest);
        assertTrue(resultado.contains("Errores de validaci\u00f3n") || resultado.contains("caracteres"));
        verify(usuarioRepository, never()).save(any(Usuario.class));
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    @DisplayName("CU01 - A4: Error por correo ya registrado [RF02]")
    void testRegistroCorreoYaRegistrado() {
        when(usuarioRepository.existsByEmail("juan@example.com")).thenReturn(true);

        String resultado = usuarioService.registrarUsuario(usuarioTest);

        assertEquals("El correo ya se encuentra registrado.", resultado);
        verify(usuarioRepository, never()).save(any(Usuario.class));
        verify(usuarioRepository, never()).saveAndFlush(any(Usuario.class));
    }

    @Test
    @DisplayName("CU04 - Flujo Principal: Actualizar perfil exitosamente [RF07, RF08]")
    void testActualizarPerfilExitoso() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioTest));
        when(usuarioRepository.existsByEmail("nuevo@example.com")).thenReturn(false);
        when(usuarioRepository.save(any(Usuario.class))).thenReturn(usuarioTest);

        Usuario resultado = usuarioService.actualizarPerfil(1L, "Juan Carlos", "nuevo@example.com", "9876543210");

        assertNotNull(resultado);
        assertEquals("Juan Carlos", resultado.getName());
        assertEquals("nuevo@example.com", resultado.getEmail());
        verify(usuarioRepository, times(1)).save(any(Usuario.class));
    }

    @Test
    @DisplayName("CU04 - A1: Error al actualizar con correo en uso")
    void testActualizarPerfilCorreoEnUso() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioTest));
        when(usuarioRepository.existsByEmail("otro@example.com")).thenReturn(true);

        Exception exception = assertThrows(IllegalArgumentException.class,
                () -> usuarioService.actualizarPerfil(1L, "Juan", "otro@example.com", "123456"));

        assertEquals("Ya existe un usuario con ese correo.", exception.getMessage());
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("CU09 - Flujo Principal: Validar rol administrador [RF17, RF18]")
    void testValidarRolAdministrador() {
        usuarioTest.setRole(Usuario.Role.ADMIN);
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioTest));

        Optional<Usuario> usuarioOpt = usuarioService.obtenerPorId(1L);
        assertTrue(usuarioOpt.isPresent());
        assertEquals(Usuario.Role.ADMIN, usuarioOpt.get().getRole());
    }

    @Test
    @DisplayName("CU11 - Flujo Principal: Editar rol de usuario [RF21]")
    void testEditarRolUsuario() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioTest));

        Usuario actualizacion = new Usuario();
        actualizacion.setEmail("juan@example.com");
        actualizacion.setName("Juan Perez");
        actualizacion.setRole(Usuario.Role.ADMIN);

        when(usuarioRepository.save(any(Usuario.class))).thenReturn(usuarioTest);

        usuarioService.actualizarUsuario(1L, actualizacion);
        verify(usuarioRepository, times(1)).save(usuarioTest);
        assertEquals(Usuario.Role.ADMIN, usuarioTest.getRole());
        assertNull(usuarioTest.getRefreshToken());
    }

    @Test
    @DisplayName("CU11 - Flujo Principal: Inactivar usuario [RF21, RF22]")
    void testInactivarUsuario() {
        when(usuarioRepository.findById(1L)).thenReturn(Optional.of(usuarioTest));
        when(usuarioRepository.save(any(Usuario.class))).thenReturn(usuarioTest);

        boolean resultado = usuarioService.inactivarUsuario(1L);

        assertTrue(resultado);
        assertNotNull(usuarioTest.getDeletedAt());
        verify(usuarioRepository, times(1)).save(usuarioTest);
    }

    @Test
    @DisplayName("CU11 - A1: Error al intentar editar usuario no encontrado")
    void testEditarUsuarioNoEncontrado() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        Usuario actualizacion = new Usuario();
        Usuario resultado = usuarioService.actualizarUsuario(99L, actualizacion);

        assertNull(resultado);
        verify(usuarioRepository, never()).save(any(Usuario.class));
    }

    @Test
    @DisplayName("CU11 - Listar todos los usuarios [RF22]")
    void testListarTodosLosUsuarios() {
        List<Usuario> usuarios = new ArrayList<>();
        usuarios.add(usuarioTest);
        when(usuarioRepository.findAll()).thenReturn(usuarios);

        List<Usuario> resultados = usuarioService.listarUsuarios();

        assertEquals(1, resultados.size());
        verify(usuarioRepository, times(1)).findAll();
    }
}
