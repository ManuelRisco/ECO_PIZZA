package com.ecopizza.ordering.application.usecase.item;

import com.ecopizza.ordering.application.port.in.OrderItemExtraManagementUseCase;
import com.ecopizza.ordering.domain.model.OrderItemExtra;
import com.ecopizza.ordering.domain.port.out.OrderItemExtraRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.List;
import java.util.Optional;

public class OrderItemExtraManagementService implements OrderItemExtraManagementUseCase {

    private final OrderItemExtraRepositoryPort extraRepositoryPort;
    private final TransactionPort transactionPort;

    public OrderItemExtraManagementService(OrderItemExtraRepositoryPort extraRepositoryPort,
                                           TransactionPort transactionPort) {
        this.extraRepositoryPort = extraRepositoryPort;
        this.transactionPort = transactionPort;
    }

    @Override
    public List<OrderItemExtra> listarTodos() {
        return extraRepositoryPort.findAll();
    }

    @Override
    public List<OrderItemExtra> obtenerPorOrderItemId(Integer orderItemId) {
        return extraRepositoryPort.findByOrderItemId(orderItemId);
    }

    @Override
    public Optional<OrderItemExtra> obtenerPorId(Integer id) {
        return extraRepositoryPort.findById(id);
    }

    @Override
    public OrderItemExtra crearOrderItemExtra(OrderItemExtra orderItemExtra) {
        return transactionPort.executeInTransaction(() -> extraRepositoryPort.save(orderItemExtra));
    }

    @Override
    public void eliminarPorOrderItemId(Integer orderItemId) {
        if (orderItemId != null) {
            transactionPort.executeInTransactionVoid(() -> extraRepositoryPort.deleteByOrderItemId(orderItemId));
        }
    }

    @Override
    public void eliminar(Integer id) {
        if (id != null) {
            transactionPort.executeInTransactionVoid(() -> extraRepositoryPort.deleteById(id));
        }
    }
}
