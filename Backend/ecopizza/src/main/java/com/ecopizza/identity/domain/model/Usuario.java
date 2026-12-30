package com.ecopizza.identity.domain.model;

import java.time.LocalDateTime;

public class Usuario {

    private Long id;
    private String email;
    private String passwordHash;
    private Role role = Role.CUSTOMER;
    private String name;
    private String phone;
    private String dni;
    private Boolean ageVerified = false;
    private String ruc;
    private String rucRazonSocial;
    private String rucDireccion;
    private Boolean rucVerified = false;
    private String refreshToken;
    private LocalDateTime refreshTokenExpiry;
    private Integer tokenVersion = 1;
    private LocalDateTime lastLogin;
    private Integer loginAttempts = 0;
    private LocalDateTime lockedUntil;
    private Boolean googleLinked = false;
    private String authProvider = "LOCAL";
    private Boolean passwordSet = true;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime deletedAt;

    public enum Role {
        CUSTOMER, ADMIN
    }

    public Usuario() {
    }

    public void incrementTokenVersion() {
        this.tokenVersion = (this.tokenVersion == null ? 1 : this.tokenVersion) + 1;
    }

    public boolean isAccountLocked() {
        return lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now());
    }

    public boolean isRefreshTokenValid() {
        return refreshToken != null &&
                refreshTokenExpiry != null &&
                refreshTokenExpiry.isAfter(LocalDateTime.now());
    }

    public void incrementLoginAttempts() {
        this.loginAttempts = (this.loginAttempts == null ? 0 : this.loginAttempts) + 1;
        if (this.loginAttempts >= 5) {
            this.lockedUntil = LocalDateTime.now().plusMinutes(15);
        }
    }

    public void resetLoginAttempts() {
        this.loginAttempts = 0;
        this.lockedUntil = null;
    }

    public boolean isActive() {
        return this.deletedAt == null;
    }

    public void softDelete() {
        this.deletedAt = LocalDateTime.now();
    }

    public void reactivate() {
        this.deletedAt = null;
    }

    public String displayName() {
        return (this.name != null && !this.name.trim().isEmpty()) ? this.name : this.email;
    }

    public void applySessionData(String newRefreshToken, LocalDateTime newExpiry, boolean resetAttempts) {
        this.refreshToken = newRefreshToken;
        this.refreshTokenExpiry = newExpiry;
        if (resetAttempts) {
            resetLoginAttempts();
            this.lastLogin = LocalDateTime.now();
        }
    }

    public void changePasswordHash(String encodedHash, boolean invalidateTokens) {
        this.passwordHash = encodedHash;
        this.passwordSet = true;
        if (invalidateTokens) {
            incrementTokenVersion();
            this.refreshToken = null;
            this.refreshTokenExpiry = null;
        }
    }

    public void changeRole(Role newRole) {
        if (this.role != null && !this.role.equals(newRole)) {
            incrementTokenVersion();
            this.refreshToken = null;
            this.refreshTokenExpiry = null;
        }
        this.role = newRole;
    }

    public void linkGoogleAccount() {
        this.googleLinked = true;
        this.authProvider = "GOOGLE";
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }
    public Boolean getAgeVerified() { return ageVerified; }
    public void setAgeVerified(Boolean ageVerified) { this.ageVerified = ageVerified; }
    public String getRuc() { return ruc; }
    public void setRuc(String ruc) { this.ruc = ruc; }
    public String getRucRazonSocial() { return rucRazonSocial; }
    public void setRucRazonSocial(String rucRazonSocial) { this.rucRazonSocial = rucRazonSocial; }
    public String getRucDireccion() { return rucDireccion; }
    public void setRucDireccion(String rucDireccion) { this.rucDireccion = rucDireccion; }
    public Boolean getRucVerified() { return rucVerified; }
    public void setRucVerified(Boolean rucVerified) { this.rucVerified = rucVerified; }
    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
    public LocalDateTime getRefreshTokenExpiry() { return refreshTokenExpiry; }
    public void setRefreshTokenExpiry(LocalDateTime refreshTokenExpiry) { this.refreshTokenExpiry = refreshTokenExpiry; }
    public Integer getTokenVersion() { return tokenVersion; }
    public void setTokenVersion(Integer tokenVersion) { this.tokenVersion = tokenVersion; }
    public LocalDateTime getLastLogin() { return lastLogin; }
    public void setLastLogin(LocalDateTime lastLogin) { this.lastLogin = lastLogin; }
    public Integer getLoginAttempts() { return loginAttempts; }
    public void setLoginAttempts(Integer loginAttempts) { this.loginAttempts = loginAttempts; }
    public LocalDateTime getLockedUntil() { return lockedUntil; }
    public void setLockedUntil(LocalDateTime lockedUntil) { this.lockedUntil = lockedUntil; }
    public Boolean getGoogleLinked() { return googleLinked; }
    public void setGoogleLinked(Boolean googleLinked) { this.googleLinked = googleLinked; }
    public String getAuthProvider() { return authProvider; }
    public void setAuthProvider(String authProvider) { this.authProvider = authProvider; }
    public Boolean getPasswordSet() { return passwordSet; }
    public void setPasswordSet(Boolean passwordSet) { this.passwordSet = passwordSet; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
}
