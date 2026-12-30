package com.ecopizza.billing.application.port.in;

import com.ecopizza.billing.application.dto.DniLookupDTO;
import com.ecopizza.billing.application.dto.RucLookupDTO;
import com.ecopizza.identity.domain.model.Usuario;

public interface IdentityDocumentLookupUseCase {

    DniLookupDTO consultarDni(String rawDni);

    Usuario configurarDniUsuario(Long userId, String rawDni, Boolean ageVerified, String optionalName);

    RucLookupDTO consultarRuc(String rawRuc);

    Usuario configurarRucUsuario(
            Long userId,
            String rawRuc,
            Boolean rucVerified,
            String razonSocial,
            String direccionFiscal
    );

    void saveRucToCache(RucLookupDTO res);
}
