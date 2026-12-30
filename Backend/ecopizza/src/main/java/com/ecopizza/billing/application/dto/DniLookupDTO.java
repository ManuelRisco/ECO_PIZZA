package com.ecopizza.billing.application.dto;

public record DniLookupDTO(
        String dni,
        String nombres,
        String apellidoPaterno,
        String apellidoMaterno,
        String nombreCompleto,
        String source
) {}
