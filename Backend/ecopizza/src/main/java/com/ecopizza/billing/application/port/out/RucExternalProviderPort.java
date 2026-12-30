package com.ecopizza.billing.application.port.out;

import com.ecopizza.billing.application.dto.RucLookupDTO;

import java.util.Optional;

public interface RucExternalProviderPort {

    Optional<RucLookupDTO> lookupRuc(String ruc);
}
