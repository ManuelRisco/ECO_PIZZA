package com.ecopizza.billing.application.usecase.identitylookup;

import com.ecopizza.billing.application.dto.DniLookupDTO;
import com.ecopizza.billing.application.dto.RucLookupDTO;
import com.ecopizza.billing.application.port.in.IdentityDocumentLookupUseCase;
import com.ecopizza.billing.application.port.out.BillingCustomerPort;
import com.ecopizza.billing.application.port.out.DniExternalProviderPort;
import com.ecopizza.billing.application.port.out.IdentityDocumentCachePort;
import com.ecopizza.billing.application.port.out.RucExternalProviderPort;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.domain.valueobject.DocumentNumber;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.ResourceNotFoundException;

import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class LookupIdentityDocumentUseCase implements IdentityDocumentLookupUseCase {

    private final BillingCustomerPort customerPort;
    private final DniExternalProviderPort dniExternalProvider;
    private final RucExternalProviderPort rucExternalProvider;
    private final IdentityDocumentCachePort documentCachePort;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;

    private final ConcurrentHashMap<String, DniLookupDTO> memoryDniCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, RucLookupDTO> memoryRucCache = new ConcurrentHashMap<>();

    public LookupIdentityDocumentUseCase(BillingCustomerPort customerPort,
                                         DniExternalProviderPort dniExternalProvider,
                                         RucExternalProviderPort rucExternalProvider,
                                         IdentityDocumentCachePort documentCachePort,
                                         TransactionPort transactionPort,
                                         CachePort cachePort) {
        this.customerPort = customerPort;
        this.dniExternalProvider = dniExternalProvider;
        this.rucExternalProvider = rucExternalProvider;
        this.documentCachePort = documentCachePort;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    @Override
    public DniLookupDTO consultarDni(String rawDni) {
        String dni = DocumentNumber.dni(rawDni).value();

        DniLookupDTO cached = memoryDniCache.get(dni);
        if (cached != null) {
            return cached;
        }

        Optional<DniLookupDTO> dbCached = documentCachePort.findDniInDbCache(dni);
        if (dbCached.isPresent()) {
            memoryDniCache.put(dni, dbCached.get());
            return dbCached.get();
        }

        Optional<DniLookupDTO> externalResult = dniExternalProvider.lookupDni(dni);
        if (externalResult.isPresent()) {
            saveDniToCache(externalResult.get());
            return externalResult.get();
        }

        Optional<DniLookupDTO> userDbResult = documentCachePort.findDniInUsersTable(dni);
        if (userDbResult.isPresent()) {
            saveDniToCache(userDbResult.get());
            return userDbResult.get();
        }

        throw new ResourceNotFoundException("No se encontraron datos en RENIEC para el DNI " + dni + ". Puede escribir su nombre manualmente.");
    }

    @Override
    public Usuario configurarDniUsuario(Long userId, String rawDni, Boolean ageVerified, String optionalName) {
        if (userId == null) {
            throw new BadRequestException("Usuario no autenticado.");
        }
        String cleanDni = DocumentNumber.dni(rawDni).value();
        if (!Boolean.TRUE.equals(ageVerified)) {
            throw new BadRequestException("Debe confirmar que es mayor de 18 a\u00f1os y titular del DNI ingresado.");
        }

        Usuario updated = transactionPort.executeInTransaction(() -> {
            Usuario usuario = customerPort.findCustomerById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado."));
            usuario.setDni(cleanDni);
            usuario.setAgeVerified(true);

            if (optionalName != null && !optionalName.isBlank()) {
                String trimmedName = optionalName.trim();
                if (!customerPort.isNameUsedByOtherUser(trimmedName, usuario.getId())) {
                    usuario.setName(trimmedName);
                }
            }
            return customerPort.saveCustomer(usuario);
        });
        if (cachePort != null) {
            cachePort.evictAll("users");
        }
        return updated;
    }

    @Override
    public RucLookupDTO consultarRuc(String rawRuc) {
        String ruc = DocumentNumber.ruc(rawRuc).value();

        RucLookupDTO cached = memoryRucCache.get(ruc);
        if (cached != null) {
            return cached;
        }

        Optional<RucLookupDTO> dbCached = documentCachePort.findRucInDbCache(ruc);
        if (dbCached.isPresent()) {
            memoryRucCache.put(ruc, dbCached.get());
            return dbCached.get();
        }

        Optional<RucLookupDTO> externalResult = rucExternalProvider.lookupRuc(ruc);
        if (externalResult.isPresent()) {
            saveRucToCache(externalResult.get());
            return externalResult.get();
        }

        Optional<RucLookupDTO> userDbResult = documentCachePort.findRucInUsersTable(ruc);
        if (userDbResult.isPresent()) {
            saveRucToCache(userDbResult.get());
            return userDbResult.get();
        }

        throw new ResourceNotFoundException("No se encontraron datos en SUNAT para el RUC " + ruc + ". Puede escribir la raz\u00f3n social manualmente.");
    }

    @Override
    public Usuario configurarRucUsuario(Long userId,
                                        String rawRuc,
                                        Boolean rucVerified,
                                        String razonSocial,
                                        String direccionFiscal) {
        if (userId == null) {
            throw new BadRequestException("Usuario no autenticado.");
        }
        String cleanRuc = DocumentNumber.ruc(rawRuc).value();
        if (!Boolean.TRUE.equals(rucVerified)) {
            throw new BadRequestException("Debe confirmar que es mayor de 18 a\u00f1os y titular o representante autorizado del RUC ingresado.");
        }

        Usuario updated = transactionPort.executeInTransaction(() -> {
            Usuario usuario = customerPort.findCustomerById(userId)
                    .orElseThrow(() -> new ResourceNotFoundException("Usuario no encontrado."));

            String cleanRazon = razonSocial != null && !razonSocial.isBlank()
                    ? razonSocial.trim().toUpperCase(Locale.ROOT)
                    : null;
            String cleanDireccion = direccionFiscal != null && !direccionFiscal.isBlank()
                    ? direccionFiscal.trim().toUpperCase(Locale.ROOT)
                    : null;

            if (cleanRazon == null) {
                try {
                    RucLookupDTO lookup = consultarRuc(cleanRuc);
                    if (lookup != null) {
                        cleanRazon = lookup.razonSocial();
                        if (cleanDireccion == null && lookup.direccion() != null && !lookup.direccion().isBlank()) {
                            cleanDireccion = lookup.direccion();
                        }
                    }
                } catch (Exception ignored) {
                }
            }

            usuario.setRuc(cleanRuc);
            if (cleanRazon != null) {
                usuario.setRucRazonSocial(cleanRazon);
            }
            if (cleanDireccion != null) {
                usuario.setRucDireccion(cleanDireccion);
            }
            usuario.setRucVerified(true);
            usuario.setAgeVerified(true);

            if (cleanRazon != null) {
                saveRucToCache(new RucLookupDTO(
                        cleanRuc,
                        cleanRazon,
                        cleanDireccion != null ? cleanDireccion : "",
                        "ACTIVO",
                        "HABIDO",
                        "",
                        "",
                        "",
                        "USER_CONFIG"
                ));
            }

            return customerPort.saveCustomer(usuario);
        });
        if (cachePort != null) {
            cachePort.evictAll("users");
        }
        return updated;
    }

    @Override
    public void saveRucToCache(RucLookupDTO res) {
        if (res == null || res.ruc() == null || res.razonSocial() == null || res.razonSocial().isBlank()) {
            return;
        }
        memoryRucCache.put(res.ruc(), res);
        documentCachePort.saveRucToDbCache(res);
    }

    private void saveDniToCache(DniLookupDTO res) {
        if (res == null || res.dni() == null || res.nombreCompleto() == null) {
            return;
        }
        memoryDniCache.put(res.dni(), res);
        documentCachePort.saveDniToDbCache(res);
    }
}
