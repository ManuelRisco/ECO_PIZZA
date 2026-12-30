package com.ecopizza.payments.application.port.out;

import java.util.Optional;

public interface PaymentCustomerPort {

    record PayerProfile(Long userId, String email, String dni, String phone) {}

    Optional<PayerProfile> findPayerByUserId(Long userId);
}
