package com.ecopizza.identity.application.dto;

import com.ecopizza.identity.domain.model.Usuario;

public record GoogleAuthResultDTO(
        Usuario usuario,
        boolean newlyCreated
) {}
