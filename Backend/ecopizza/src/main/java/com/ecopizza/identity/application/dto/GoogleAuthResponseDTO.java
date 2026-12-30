package com.ecopizza.identity.application.dto;

public record GoogleAuthResponseDTO(
        String token,
        String refreshToken,
        UsuarioDTO usuario,
        boolean newlyCreated,
        boolean requiresPasswordSetup
) {}
