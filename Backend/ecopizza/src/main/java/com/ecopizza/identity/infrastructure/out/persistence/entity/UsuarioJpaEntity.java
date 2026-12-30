package com.ecopizza.identity.infrastructure.out.persistence.entity;

import com.ecopizza.identity.domain.model.Usuario;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class UsuarioJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Usuario.Role role = Usuario.Role.CUSTOMER;

    @Column(name = "name", length = 100)
    private String name;

    @Column(name = "phone", length = 20)
    private String phone;

    @Column(name = "dni", length = 15)
    private String dni;

    @Column(name = "age_verified", nullable = false)
    private Boolean ageVerified = false;

    @Column(name = "ruc", length = 15)
    private String ruc;

    @Column(name = "ruc_razon_social", length = 255)
    private String rucRazonSocial;

    @Column(name = "ruc_direccion", length = 300)
    private String rucDireccion;

    @Column(name = "ruc_verified", nullable = false)
    private Boolean rucVerified = false;

    @Column(name = "refresh_token", length = 512)
    private String refreshToken;

    @Column(name = "refresh_token_expiry")
    private LocalDateTime refreshTokenExpiry;

    @Column(name = "token_version", nullable = false)
    private Integer tokenVersion = 1;

    @Column(name = "last_login")
    private LocalDateTime lastLogin;

    @Column(name = "login_attempts", nullable = false)
    private Integer loginAttempts = 0;

    @Column(name = "locked_until")
    private LocalDateTime lockedUntil;

    @Column(name = "google_linked", nullable = false)
    private Boolean googleLinked = false;

    @Column(name = "auth_provider", length = 30)
    private String authProvider = "LOCAL";

    @Column(name = "password_set", nullable = false)
    private Boolean passwordSet = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.googleLinked == null) {
            this.googleLinked = false;
        }
        if (this.authProvider == null || this.authProvider.isBlank()) {
            this.authProvider = Boolean.TRUE.equals(this.googleLinked) ? "GOOGLE" : "LOCAL";
        }
        if (this.passwordSet == null) {
            this.passwordSet = true;
        }
        if (this.ageVerified == null) {
            this.ageVerified = (this.dni != null && !this.dni.isBlank()) || Boolean.TRUE.equals(this.rucVerified);
        }
        if (this.rucVerified == null) {
            this.rucVerified = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        if (this.ageVerified == null) {
            this.ageVerified = (this.dni != null && !this.dni.isBlank()) || Boolean.TRUE.equals(this.rucVerified);
        }
        if (this.rucVerified == null) {
            this.rucVerified = false;
        }
    }
}
