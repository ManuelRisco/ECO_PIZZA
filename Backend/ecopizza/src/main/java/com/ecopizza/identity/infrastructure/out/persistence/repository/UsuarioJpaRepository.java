package com.ecopizza.identity.infrastructure.out.persistence.repository;

import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.infrastructure.out.persistence.entity.UsuarioJpaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioJpaRepository extends JpaRepository<UsuarioJpaEntity, Long> {

    boolean existsByEmail(String email);

    boolean existsByName(String name);

    Optional<UsuarioJpaEntity> findByEmail(String email);

    Optional<UsuarioJpaEntity> findByName(String name);

    List<UsuarioJpaEntity> findByRoleAndDeletedAtIsNull(Usuario.Role role);
}
