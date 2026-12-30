package com.ecopizza.identity.application.mapper;

import com.ecopizza.identity.application.dto.UsuarioCreateDTO;
import com.ecopizza.identity.application.dto.UsuarioDTO;
import com.ecopizza.identity.domain.model.Usuario;

import java.util.List;

public class UsuarioMapper {

    public UsuarioDTO toDto(Usuario usuario) {
        return usuario == null ? null : new UsuarioDTO(usuario);
    }

    public Usuario toEntity(UsuarioCreateDTO usuarioDTO) {
        if (usuarioDTO == null) {
            return null;
        }
        Usuario usuario = new Usuario();
        usuario.setEmail(usuarioDTO.getEmail());
        usuario.setPasswordHash(usuarioDTO.getPassword());
        usuario.setName(usuarioDTO.getName());
        usuario.setPhone(usuarioDTO.getPhone());
        usuario.setDni(usuarioDTO.getDni());
        usuario.setAgeVerified(usuarioDTO.getAgeVerified());
        if (usuarioDTO.getRole() != null) {
            usuario.setRole(usuarioDTO.getRole());
        }
        return usuario;
    }

    public List<UsuarioDTO> toDtoList(List<Usuario> usuarios) {
        if (usuarios == null) {
            return List.of();
        }
        return usuarios.stream().map(this::toDto).toList();
    }

    public void updateEntityFromDto(UsuarioCreateDTO usuarioDTO, Usuario usuario) {
        if (usuarioDTO == null || usuario == null) {
            return;
        }
        if (usuarioDTO.getEmail() != null) {
            usuario.setEmail(usuarioDTO.getEmail());
        }
        if (usuarioDTO.getPassword() != null) {
            usuario.setPasswordHash(usuarioDTO.getPassword());
        }
        if (usuarioDTO.getName() != null) {
            usuario.setName(usuarioDTO.getName());
        }
        if (usuarioDTO.getPhone() != null) {
            usuario.setPhone(usuarioDTO.getPhone());
        }
        if (usuarioDTO.getDni() != null) {
            usuario.setDni(usuarioDTO.getDni());
        }
        if (usuarioDTO.getAgeVerified() != null) {
            usuario.setAgeVerified(usuarioDTO.getAgeVerified());
        }
        if (usuarioDTO.getRole() != null) {
            usuario.setRole(usuarioDTO.getRole());
        }
    }
}
