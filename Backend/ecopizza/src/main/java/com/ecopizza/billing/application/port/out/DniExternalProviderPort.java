package com.ecopizza.billing.application.port.out;

import com.ecopizza.billing.application.dto.DniLookupDTO;

import java.util.Optional;

public interface DniExternalProviderPort {

    Optional<DniLookupDTO> lookupDni(String dni);
}
