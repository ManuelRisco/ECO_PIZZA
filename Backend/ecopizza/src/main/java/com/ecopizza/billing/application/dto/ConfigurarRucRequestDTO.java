package com.ecopizza.billing.application.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ConfigurarRucRequestDTO(
        String ruc,
        Boolean rucVerified,
        String razonSocial,
        String direccionFiscal
) {}
