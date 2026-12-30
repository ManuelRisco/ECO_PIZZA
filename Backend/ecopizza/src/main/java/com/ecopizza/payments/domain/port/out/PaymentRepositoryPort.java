package com.ecopizza.payments.domain.port.out;

import com.ecopizza.payments.domain.model.Payment;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface PaymentRepositoryPort {

    List<Payment> findAll();

    Optional<Payment> findById(Integer id);

    Optional<Payment> findByOrderId(Integer orderId);

    Payment save(Payment payment);

    boolean existsById(Integer id);

    void deleteById(Integer id);

    boolean existsByPaymentMethodId(Integer paymentMethodId);

    Set<Integer> findPaymentMethodIdsInUse();
}
