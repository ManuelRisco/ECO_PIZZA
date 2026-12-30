package com.ecopizza.ordering.application.usecase.order;

import com.ecopizza.ordering.application.port.in.OrderManagementUseCase;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.ordering.domain.port.out.OrderRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.List;
import java.util.Optional;

public class OrderManagementService implements OrderManagementUseCase {

    private final OrderRepositoryPort orderRepositoryPort;
    private final TransactionPort transactionPort;

    public OrderManagementService(OrderRepositoryPort orderRepositoryPort, TransactionPort transactionPort) {
        this.orderRepositoryPort = orderRepositoryPort;
        this.transactionPort = transactionPort;
    }

    @Override
    public List<Order> listarOrders() {
        return orderRepositoryPort.findTop100ByOrderByCreatedAtDesc();
    }

    @Override
    public Optional<Order> obtenerPorId(Integer id) {
        return orderRepositoryPort.findById(id);
    }

    @Override
    public List<Order> obtenerPorUserId(Integer userId) {
        return orderRepositoryPort.findByUserId(userId);
    }

    @Override
    public List<Order> obtenerPorStatus(Order.OrderStatus status) {
        return orderRepositoryPort.findByStatus(status);
    }

    @Override
    public Order crearOrder(Order order) {
        return transactionPort.executeInTransaction(() -> orderRepositoryPort.save(order));
    }

    @Override
    public Order actualizarOrder(Integer id, Order orderActualizada) {
        return transactionPort.executeInTransaction(() -> {
            Order existing = orderRepositoryPort.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Order no encontrado"));
            existing.mergeUpdatesFrom(orderActualizada);
            return orderRepositoryPort.save(existing);
        });
    }

    @Override
    public void eliminarOrder(Integer id) {
        transactionPort.executeInTransactionVoid(() -> {
            if (!orderRepositoryPort.existsById(id)) {
                throw new IllegalArgumentException("Order no encontrado");
            }
            orderRepositoryPort.deleteById(id);
        });
    }
}
