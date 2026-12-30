package com.ecopizza.identity.application.dto;

public record PasswordResetConfirmResponseDTO(
        boolean reset,
        String email
) {}
