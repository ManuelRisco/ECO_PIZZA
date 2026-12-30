package com.ecopizza.payments.application.port.in;

import com.ecopizza.payments.domain.model.Payment;

import java.util.List;
import java.util.Optional;

public interface PaymentManagementUseCase {

    List<Payment> listarPayments();

    Optional<Payment> obtenerPorId(Integer id);

    Optional<Payment> obtenerPorOrderId(Integer orderId);

    Payment crearPayment(Payment payment);

    Payment actualizarPayment(Integer id, Payment payment);

    void eliminarPayment(Integer id);

    void updateStatusByOrderIdIfPresent(Integer orderId, Payment.PaymentStatus newStatus);
}
