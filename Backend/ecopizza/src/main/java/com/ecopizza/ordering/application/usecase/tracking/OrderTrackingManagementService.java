package com.ecopizza.ordering.application.usecase.tracking;

import com.ecopizza.ordering.application.port.in.OrderTrackingManagementUseCase;
import com.ecopizza.ordering.domain.model.OrderTracking;
import com.ecopizza.ordering.domain.port.out.OrderTrackingRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.List;
import java.util.Optional;

public class OrderTrackingManagementService implements OrderTrackingManagementUseCase {

    private final OrderTrackingRepositoryPort trackingRepositoryPort;
    private final TransactionPort transactionPort;

    public OrderTrackingManagementService(OrderTrackingRepositoryPort trackingRepositoryPort,
                                          TransactionPort transactionPort) {
        this.trackingRepositoryPort = trackingRepositoryPort;
        this.transactionPort = transactionPort;
    }

    @Override
    public List<OrderTracking> listarOrderTrackings() {
        return trackingRepositoryPort.findAll();
    }

    @Override
    public Optional<OrderTracking> obtenerPorId(Integer id) {
        return trackingRepositoryPort.findById(id);
    }

    @Override
    public List<OrderTracking> obtenerPorOrderId(Integer orderId) {
        return trackingRepositoryPort.findByOrderId(orderId);
    }

    @Override
    public OrderTracking crearOrderTracking(OrderTracking orderTracking) {
        return transactionPort.executeInTransaction(() -> trackingRepositoryPort.save(orderTracking));
    }

    @Override
    public void eliminarOrderTracking(Integer id) {
        transactionPort.executeInTransactionVoid(() -> {
            if (!trackingRepositoryPort.existsById(id)) {
                throw new IllegalArgumentException("OrderTracking no encontrado");
            }
            trackingRepositoryPort.deleteById(id);
        });
    }
}
