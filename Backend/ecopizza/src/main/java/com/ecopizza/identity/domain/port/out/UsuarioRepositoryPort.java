package com.ecopizza.identity.domain.port.out;

import com.ecopizza.identity.domain.model.Usuario;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepositoryPort {

    Usuario save(Usuario usuario);

    Usuario saveAndFlush(Usuario usuario);

    Optional<Usuario> findById(Long id);

    List<Usuario> findAll();

    List<Usuario> findAllById(Collection<Long> ids);

    boolean existsByEmail(String email);

    boolean existsByName(String name);

    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByName(String name);

    List<Usuario> findByRoleAndDeletedAtIsNull(Usuario.Role role);
}
