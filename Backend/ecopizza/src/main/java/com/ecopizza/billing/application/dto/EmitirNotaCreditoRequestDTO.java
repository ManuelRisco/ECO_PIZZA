package com.ecopizza.billing.application.dto;

public record EmitirNotaCreditoRequestDTO(
        String motivo,
        Boolean enviarCorreo
) {}
