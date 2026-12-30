package com.ecopizza.billing.application.port.out;

import com.ecopizza.billing.application.dto.DniLookupDTO;
import com.ecopizza.billing.application.dto.RucLookupDTO;

import java.util.Optional;

public interface IdentityDocumentCachePort {

    Optional<DniLookupDTO> findDniInDbCache(String dni);

    Optional<DniLookupDTO> findDniInUsersTable(String dni);

    void saveDniToDbCache(DniLookupDTO result);

    Optional<RucLookupDTO> findRucInDbCache(String ruc);

    Optional<RucLookupDTO> findRucInUsersTable(String ruc);

    void saveRucToDbCache(RucLookupDTO result);
}
