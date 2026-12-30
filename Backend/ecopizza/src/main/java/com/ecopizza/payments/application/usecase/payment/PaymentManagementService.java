package com.ecopizza.payments.application.usecase.payment;

import com.ecopizza.payments.application.port.in.PaymentManagementUseCase;
import com.ecopizza.payments.domain.model.Payment;
import com.ecopizza.payments.domain.port.out.PaymentRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.List;
import java.util.Optional;

public class PaymentManagementService implements PaymentManagementUseCase {

    private final PaymentRepositoryPort paymentRepositoryPort;
    private final TransactionPort transactionPort;

    public PaymentManagementService(PaymentRepositoryPort paymentRepositoryPort,
                                    TransactionPort transactionPort) {
        this.paymentRepositoryPort = paymentRepositoryPort;
        this.transactionPort = transactionPort;
    }

    @Override
    public List<Payment> listarPayments() {
        return transactionPort.executeReadOnly(paymentRepositoryPort::findAll);
    }

    @Override
    public Optional<Payment> obtenerPorId(Integer id) {
        return transactionPort.executeReadOnly(() -> paymentRepositoryPort.findById(id));
    }

    @Override
    public Optional<Payment> obtenerPorOrderId(Integer orderId) {
        return transactionPort.executeReadOnly(() -> paymentRepositoryPort.findByOrderId(orderId));
    }

    @Override
    public Payment crearPayment(Payment payment) {
        return transactionPort.executeInTransaction(() -> paymentRepositoryPort.save(payment));
    }

    @Override
    public Payment actualizarPayment(Integer id, Payment payment) {
        return transactionPort.executeInTransaction(() -> {
            Payment existingPayment = paymentRepositoryPort.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Payment no encontrado"));
            existingPayment.updateDetails(
                    payment.getStatus(),
                    payment.getAmount(),
                    payment.getTransactionId(),
                    payment.getPaymentMethodId());
            return paymentRepositoryPort.save(existingPayment);
        });
    }

    @Override
    public void eliminarPayment(Integer id) {
        transactionPort.executeInTransactionVoid(() -> {
            if (!paymentRepositoryPort.existsById(id)) {
                throw new IllegalArgumentException("Payment no encontrado");
            }
            paymentRepositoryPort.deleteById(id);
        });
    }

    @Override
    public void updateStatusByOrderIdIfPresent(Integer orderId, Payment.PaymentStatus newStatus) {
        if (orderId == null || newStatus == null) {
            return;
        }
        transactionPort.executeInTransactionVoid(() ->
                paymentRepositoryPort.findByOrderId(orderId).ifPresent(payment -> {
                    if (payment.getStatus() != newStatus) {
                        payment.updateDetails(
                                newStatus,
                                payment.getAmount(),
                                payment.getTransactionId(),
                                payment.getPaymentMethodId());
                        paymentRepositoryPort.save(payment);
                    }
                }));
    }
}
