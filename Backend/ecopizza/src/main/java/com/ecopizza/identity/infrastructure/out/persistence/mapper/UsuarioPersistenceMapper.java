package com.ecopizza.identity.infrastructure.out.persistence.mapper;

import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.infrastructure.out.persistence.entity.UsuarioJpaEntity;
import org.springframework.stereotype.Component;

@Component
public class UsuarioPersistenceMapper {

    public Usuario toDomain(UsuarioJpaEntity entity) {
        if (entity == null) {
            return null;
        }
        Usuario domain = new Usuario();
        domain.setId(entity.getId());
        domain.setEmail(entity.getEmail());
        domain.setPasswordHash(entity.getPasswordHash());
        domain.setRole(entity.getRole());
        domain.setName(entity.getName());
        domain.setPhone(entity.getPhone());
        domain.setDni(entity.getDni());
        domain.setAgeVerified(entity.getAgeVerified());
        domain.setRuc(entity.getRuc());
        domain.setRucRazonSocial(entity.getRucRazonSocial());
        domain.setRucDireccion(entity.getRucDireccion());
        domain.setRucVerified(entity.getRucVerified());
        domain.setRefreshToken(entity.getRefreshToken());
        domain.setRefreshTokenExpiry(entity.getRefreshTokenExpiry());
        domain.setTokenVersion(entity.getTokenVersion());
        domain.setLastLogin(entity.getLastLogin());
        domain.setLoginAttempts(entity.getLoginAttempts());
        domain.setLockedUntil(entity.getLockedUntil());
        domain.setGoogleLinked(entity.getGoogleLinked());
        domain.setAuthProvider(entity.getAuthProvider());
        domain.setPasswordSet(entity.getPasswordSet());
        domain.setCreatedAt(entity.getCreatedAt());
        domain.setUpdatedAt(entity.getUpdatedAt());
        domain.setDeletedAt(entity.getDeletedAt());
        return domain;
    }

    public UsuarioJpaEntity toEntity(Usuario domain) {
        if (domain == null) {
            return null;
        }
        UsuarioJpaEntity entity = new UsuarioJpaEntity();
        entity.setId(domain.getId());
        entity.setEmail(domain.getEmail());
        entity.setPasswordHash(domain.getPasswordHash());
        entity.setRole(domain.getRole() != null ? domain.getRole() : Usuario.Role.CUSTOMER);
        entity.setName(domain.getName());
        entity.setPhone(domain.getPhone());
        entity.setDni(domain.getDni());
        entity.setAgeVerified(domain.getAgeVerified());
        entity.setRuc(domain.getRuc());
        entity.setRucRazonSocial(domain.getRucRazonSocial());
        entity.setRucDireccion(domain.getRucDireccion());
        entity.setRucVerified(domain.getRucVerified());
        entity.setRefreshToken(domain.getRefreshToken());
        entity.setRefreshTokenExpiry(domain.getRefreshTokenExpiry());
        entity.setTokenVersion(domain.getTokenVersion() != null ? domain.getTokenVersion() : 1);
        entity.setLastLogin(domain.getLastLogin());
        entity.setLoginAttempts(domain.getLoginAttempts() != null ? domain.getLoginAttempts() : 0);
        entity.setLockedUntil(domain.getLockedUntil());
        entity.setGoogleLinked(domain.getGoogleLinked() != null ? domain.getGoogleLinked() : false);
        entity.setAuthProvider(domain.getAuthProvider() != null ? domain.getAuthProvider() : "LOCAL");
        entity.setPasswordSet(domain.getPasswordSet() != null ? domain.getPasswordSet() : true);
        entity.setCreatedAt(domain.getCreatedAt());
        entity.setUpdatedAt(domain.getUpdatedAt());
        entity.setDeletedAt(domain.getDeletedAt());
        return entity;
    }
}
