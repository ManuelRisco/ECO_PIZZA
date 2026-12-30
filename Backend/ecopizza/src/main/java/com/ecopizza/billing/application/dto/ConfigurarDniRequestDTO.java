package com.ecopizza.billing.application.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ConfigurarDniRequestDTO(
        String dni,
        Boolean ageVerified,
        String name
) {}
