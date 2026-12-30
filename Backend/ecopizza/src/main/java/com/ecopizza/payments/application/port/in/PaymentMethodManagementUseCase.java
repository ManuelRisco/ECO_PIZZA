package com.ecopizza.payments.application.port.in;

import com.ecopizza.payments.domain.model.PaymentMethod;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface PaymentMethodManagementUseCase {

    List<PaymentMethod> obtenerTodos();

    List<PaymentMethod> obtenerTodos(boolean includeDeleted);

    Optional<PaymentMethod> obtenerPorId(Integer id);

    List<PaymentMethod> obtenerActivos();

    PaymentMethod crearMetodoPago(PaymentMethod paymentMethod);

    PaymentMethod actualizarMetodoPago(Integer id, PaymentMethod paymentMethodActualizado);

    boolean isInUse(Integer id);

    Set<Integer> getPaymentMethodIdsInUse();

    boolean eliminarMetodoPago(Integer id);

    boolean restaurarMetodoPago(Integer id);

    boolean existsByName(String name);

    PaymentMethod cambiarEstado(Integer id, boolean isActive);
}
