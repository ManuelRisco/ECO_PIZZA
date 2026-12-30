package com.ecopizza.identity.application.port.out;

import com.ecopizza.identity.application.dto.GoogleConfigDTO;
import com.ecopizza.identity.application.dto.GoogleIdentityPayloadDTO;

public interface GoogleIdentityProviderPort {

    boolean isCloudConfigured();

    boolean isDevModeAvailable();

    GoogleConfigDTO getPublicConfig();

    GoogleIdentityPayloadDTO verifyIdToken(String idToken);

    GoogleIdentityPayloadDTO verifyAccessToken(String accessToken);
}
