package com.ecopizza.identity.application.usecase.address;

import com.ecopizza.identity.application.port.in.AddressManagementUseCase;
import com.ecopizza.identity.domain.model.Address;
import com.ecopizza.identity.domain.port.out.AddressRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AddressManagementService implements AddressManagementUseCase {

    private final AddressRepositoryPort addressRepositoryPort;
    private final TransactionPort transactionPort;

    public AddressManagementService(AddressRepositoryPort addressRepositoryPort,
                                    TransactionPort transactionPort) {
        this.addressRepositoryPort = addressRepositoryPort;
        this.transactionPort = transactionPort;
    }

    @Override
    public List<Address> listarAddresses() {
        return transactionPort.executeReadOnly(() ->
                addressRepositoryPort.findAll().stream()
                        .filter(Address::isActive)
                        .toList());
    }

    @Override
    public Optional<Address> obtenerPorId(Integer id) {
        if (id == null) {
            return Optional.empty();
        }
        return transactionPort.executeReadOnly(() ->
                addressRepositoryPort.findById(id).filter(Address::isActive));
    }

    @Override
    public List<Address> obtenerPorUserId(Integer userId) {
        if (userId == null) {
            return List.of();
        }
        return transactionPort.executeReadOnly(() -> {
            List<Address> raw = addressRepositoryPort.findByUserIdAndDeletedAtIsNull(userId);
            Map<String, Address> uniqueBySignature = new LinkedHashMap<>();
            for (Address addr : raw) {
                uniqueBySignature.putIfAbsent(addr.normalizedSignature(), addr);
            }
            return new ArrayList<>(uniqueBySignature.values());
        });
    }

    @Override
    public Address crearAddress(Address address) {
        return transactionPort.executeInTransaction(() -> {
            address.normalizeFields();

            if (address.getUserId() != null) {
                String targetKey = address.normalizedSignature();
                List<Address> existingList = addressRepositoryPort.findByUserIdAndDeletedAtIsNull(address.getUserId());
                for (Address existing : existingList) {
                    if (targetKey.equals(existing.normalizedSignature())) {
                        boolean changed = false;
                        if (address.getReference() != null && !address.getReference().isBlank()
                                && !address.getReference().equals(existing.getReference())) {
                            existing.setReference(address.getReference());
                            changed = true;
                        }
                        if (Boolean.TRUE.equals(address.getIsDefault()) && !Boolean.TRUE.equals(existing.getIsDefault())) {
                            existing.setIsDefault(true);
                            changed = true;
                        }
                        return changed ? addressRepositoryPort.save(existing) : existing;
                    }
                }
            }

            return addressRepositoryPort.save(address);
        });
    }

    @Override
    public Address actualizarAddress(Integer id, Address address) {
        return transactionPort.executeInTransaction(() -> {
            if (!addressRepositoryPort.existsById(id)) {
                throw new IllegalArgumentException("Address no encontrado");
            }
            address.normalizeFields();
            address.setId(id);
            return addressRepositoryPort.save(address);
        });
    }

    @Override
    public void eliminarAddress(Integer id) {
        transactionPort.executeInTransactionVoid(() -> {
            Address address = addressRepositoryPort.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Address no encontrado"));
            address.softDelete();
            addressRepositoryPort.save(address);
        });
    }
}
