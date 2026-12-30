package com.ecopizza.payments.domain.port.out;

import com.ecopizza.payments.domain.model.PaymentMethod;

import java.util.List;
import java.util.Optional;

public interface PaymentMethodRepositoryPort {

    List<PaymentMethod> findAll();

    Optional<PaymentMethod> findById(Integer id);

    List<PaymentMethod> findByDeletedAtIsNullOrderByDisplayOrderAsc();

    List<PaymentMethod> findByActiveAndDeletedAtIsNullOrderByDisplayOrderAsc(boolean active);

    Optional<PaymentMethod> findByName(String name);

    boolean existsByNameAndDeletedAtIsNull(String name);

    boolean existsByDisplayOrderAndDeletedAtIsNull(int displayOrder);

    boolean existsByDisplayOrderAndDeletedAtIsNullAndIdNot(int displayOrder, Integer id);

    PaymentMethod save(PaymentMethod paymentMethod);
}
