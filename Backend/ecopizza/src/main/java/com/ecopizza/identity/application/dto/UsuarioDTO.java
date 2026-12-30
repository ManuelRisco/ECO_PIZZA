package com.ecopizza.identity.application.dto;

import com.ecopizza.identity.domain.model.Usuario;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class UsuarioDTO {
    private Long id;
    private String email;
    private String name;
    private String phone;
    private String dni;
    private Boolean ageVerified;
    private String ruc;
    private String rucRazonSocial;
    private String rucDireccion;
    private Boolean rucVerified;
    private Usuario.Role role;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
    private LocalDateTime lastLogin;
    private Integer loginAttempts;
    private LocalDateTime lockedUntil;
    private Boolean googleLinked;
    private String authProvider;
    private Boolean passwordSet;

    public UsuarioDTO(Usuario usuario) {
        this.id = usuario.getId();
        this.email = usuario.getEmail();
        this.name = usuario.getName();
        this.phone = usuario.getPhone();
        this.dni = usuario.getDni();
        this.ageVerified = Boolean.TRUE.equals(usuario.getAgeVerified());
        this.ruc = usuario.getRuc();
        this.rucRazonSocial = usuario.getRucRazonSocial();
        this.rucDireccion = usuario.getRucDireccion();
        this.rucVerified = Boolean.TRUE.equals(usuario.getRucVerified());
        this.role = usuario.getRole();
        this.createdAt = usuario.getCreatedAt();
        this.deletedAt = usuario.getDeletedAt();
        this.lastLogin = usuario.getLastLogin();
        this.loginAttempts = usuario.getLoginAttempts();
        this.lockedUntil = usuario.getLockedUntil();
        this.googleLinked = Boolean.TRUE.equals(usuario.getGoogleLinked());
        this.authProvider = usuario.getAuthProvider() != null ? usuario.getAuthProvider() : "LOCAL";
        this.passwordSet = usuario.getPasswordSet() == null ? true : usuario.getPasswordSet();
    }
}
