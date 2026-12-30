package com.ecopizza.payments.application.usecase.method;

import com.ecopizza.payments.application.port.in.PaymentMethodManagementUseCase;
import com.ecopizza.payments.domain.model.PaymentMethod;
import com.ecopizza.payments.domain.port.out.PaymentMethodRepositoryPort;
import com.ecopizza.payments.domain.port.out.PaymentRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public class PaymentMethodManagementService implements PaymentMethodManagementUseCase {

    private static final String CACHE_ALL = "paymentMethods";
    private static final String CACHE_ACTIVE = "paymentMethodsActivos";
    private static final List<String> ALL_CACHES = List.of(CACHE_ALL, CACHE_ACTIVE);

    private final PaymentMethodRepositoryPort paymentMethodRepositoryPort;
    private final PaymentRepositoryPort paymentRepositoryPort;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;

    public PaymentMethodManagementService(PaymentMethodRepositoryPort paymentMethodRepositoryPort,
                                          PaymentRepositoryPort paymentRepositoryPort,
                                          TransactionPort transactionPort,
                                          CachePort cachePort) {
        this.paymentMethodRepositoryPort = paymentMethodRepositoryPort;
        this.paymentRepositoryPort = paymentRepositoryPort;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
    }

    @Override
    public List<PaymentMethod> obtenerTodos() {
        return cachePort.getOrCompute(CACHE_ALL, "all",
                () -> transactionPort.executeReadOnly(paymentMethodRepositoryPort::findByDeletedAtIsNullOrderByDisplayOrderAsc));
    }

    @Override
    public List<PaymentMethod> obtenerTodos(boolean includeDeleted) {
        if (includeDeleted) {
            return transactionPort.executeReadOnly(paymentMethodRepositoryPort::findAll);
        }
        return obtenerTodos();
    }

    @Override
    public Optional<PaymentMethod> obtenerPorId(Integer id) {
        return transactionPort.executeReadOnly(() -> paymentMethodRepositoryPort.findById(id));
    }

    @Override
    public List<PaymentMethod> obtenerActivos() {
        return cachePort.getOrCompute(CACHE_ACTIVE, "active",
                () -> transactionPort.executeReadOnly(
                        () -> paymentMethodRepositoryPort.findByActiveAndDeletedAtIsNullOrderByDisplayOrderAsc(true)));
    }

    @Override
    public PaymentMethod crearMetodoPago(PaymentMethod paymentMethod) {
        if (paymentMethod.getName() == null || paymentMethod.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Debe ingresar un nombre v\u00e1lido.");
        }

        PaymentMethod saved = transactionPort.executeInTransaction(() -> {
            Optional<PaymentMethod> existingOpt = paymentMethodRepositoryPort.findByName(paymentMethod.getName());
            if (existingOpt.isPresent()) {
                PaymentMethod existing = existingOpt.get();
                if (existing.isDeleted()) {
                    existing.restore();
                    existing.updateDetails(
                            existing.getName(),
                            paymentMethod.getDescription(),
                            paymentMethod.isActive(),
                            paymentMethod.getDisplayOrder());
                    return paymentMethodRepositoryPort.save(existing);
                }
                throw new IllegalArgumentException("El m\u00e9todo de pago ya existe.");
            }

            if (paymentMethodRepositoryPort.existsByDisplayOrderAndDeletedAtIsNull(paymentMethod.getDisplayOrder())) {
                throw new IllegalArgumentException(
                        "El orden de visualizaci\u00f3n " + paymentMethod.getDisplayOrder() + " ya est\u00e1 en uso");
            }
            return paymentMethodRepositoryPort.save(paymentMethod);
        });
        cachePort.evictAll(ALL_CACHES);
        return saved;
    }

    @Override
    public PaymentMethod actualizarMetodoPago(Integer id, PaymentMethod paymentMethodActualizado) {
        if (paymentMethodActualizado.getName() == null || paymentMethodActualizado.getName().trim().isEmpty()) {
            throw new IllegalArgumentException("Debe ingresar un nombre v\u00e1lido.");
        }

        PaymentMethod updated = transactionPort.executeInTransaction(() -> {
            Optional<PaymentMethod> paymentMethodOpt = paymentMethodRepositoryPort.findById(id);
            if (paymentMethodOpt.isEmpty()) {
                return null;
            }
            PaymentMethod paymentMethod = paymentMethodOpt.get();

            if (!paymentMethod.getName().equals(paymentMethodActualizado.getName())
                    && paymentMethodRepositoryPort.existsByNameAndDeletedAtIsNull(paymentMethodActualizado.getName())) {
                throw new IllegalArgumentException("El m\u00e9todo de pago ya existe.");
            }

            if (paymentMethodRepositoryPort.existsByDisplayOrderAndDeletedAtIsNullAndIdNot(
                    paymentMethodActualizado.getDisplayOrder(), id)) {
                throw new IllegalArgumentException("El orden de visualizaci\u00f3n "
                        + paymentMethodActualizado.getDisplayOrder() + " ya est\u00e1 en uso por otro m\u00e9todo de pago");
            }

            paymentMethod.updateDetails(
                    paymentMethodActualizado.getName(),
                    paymentMethodActualizado.getDescription(),
                    paymentMethodActualizado.isActive(),
                    paymentMethodActualizado.getDisplayOrder());
            if (paymentMethodActualizado.getDeletedAt() != null) {
                paymentMethod.setDeletedAt(paymentMethodActualizado.getDeletedAt());
            }
            return paymentMethodRepositoryPort.save(paymentMethod);
        });
        cachePort.evictAll(ALL_CACHES);
        return updated;
    }

    @Override
    public boolean isInUse(Integer id) {
        return transactionPort.executeReadOnly(() -> paymentRepositoryPort.existsByPaymentMethodId(id));
    }

    @Override
    public Set<Integer> getPaymentMethodIdsInUse() {
        return transactionPort.executeReadOnly(paymentRepositoryPort::findPaymentMethodIdsInUse);
    }

    @Override
    public boolean eliminarMetodoPago(Integer id) {
        boolean result = transactionPort.executeInTransaction(() -> {
            Optional<PaymentMethod> paymentMethodOpt = paymentMethodRepositoryPort.findById(id);
            if (paymentMethodOpt.isPresent()) {
                PaymentMethod pm = paymentMethodOpt.get();
                pm.softDelete();
                paymentMethodRepositoryPort.save(pm);
                return true;
            }
            return false;
        });
        if (result) {
            cachePort.evictAll(ALL_CACHES);
        }
        return result;
    }

    @Override
    public boolean restaurarMetodoPago(Integer id) {
        boolean result = transactionPort.executeInTransaction(() -> {
            Optional<PaymentMethod> paymentMethodOpt = paymentMethodRepositoryPort.findById(id);
            if (paymentMethodOpt.isPresent()) {
                PaymentMethod pm = paymentMethodOpt.get();
                pm.restore();
                paymentMethodRepositoryPort.save(pm);
                return true;
            }
            return false;
        });
        if (result) {
            cachePort.evictAll(ALL_CACHES);
        }
        return result;
    }

    @Override
    public boolean existsByName(String name) {
        return transactionPort.executeReadOnly(() -> paymentMethodRepositoryPort.existsByNameAndDeletedAtIsNull(name));
    }

    @Override
    public PaymentMethod cambiarEstado(Integer id, boolean isActive) {
        PaymentMethod updated = transactionPort.executeInTransaction(() -> {
            Optional<PaymentMethod> paymentMethodOpt = paymentMethodRepositoryPort.findById(id);
            if (paymentMethodOpt.isPresent()) {
                PaymentMethod paymentMethod = paymentMethodOpt.get();
                paymentMethod.changeActiveStatus(isActive);
                return paymentMethodRepositoryPort.save(paymentMethod);
            }
            return null;
        });
        if (updated != null) {
            cachePort.evictAll(ALL_CACHES);
        }
        return updated;
    }
}
