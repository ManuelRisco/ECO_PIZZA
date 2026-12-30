package com.ecopizza.identity.application.dto;

public record GoogleConfigDTO(
        String clientId,
        boolean googleCloudConfigured,
        boolean clientSecretConfigured,
        boolean allowQuickGoogleSignIn
) {}
