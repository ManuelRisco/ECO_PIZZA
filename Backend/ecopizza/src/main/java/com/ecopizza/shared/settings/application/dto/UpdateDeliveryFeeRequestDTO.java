package com.ecopizza.shared.settings.application.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public record UpdateDeliveryFeeRequestDTO(
        BigDecimal deliveryFee
) {}
