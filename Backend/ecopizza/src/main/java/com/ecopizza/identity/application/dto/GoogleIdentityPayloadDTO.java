package com.ecopizza.identity.application.dto;

public record GoogleIdentityPayloadDTO(
        String email,
        String name,
        String sub,
        boolean verified
) {}
