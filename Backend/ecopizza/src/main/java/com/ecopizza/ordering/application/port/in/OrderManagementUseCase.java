package com.ecopizza.ordering.application.port.in;

import com.ecopizza.ordering.domain.model.Order;

import java.util.List;
import java.util.Optional;

public interface OrderManagementUseCase {

    List<Order> listarOrders();

    Optional<Order> obtenerPorId(Integer id);

    List<Order> obtenerPorUserId(Integer userId);

    List<Order> obtenerPorStatus(Order.OrderStatus status);

    Order crearOrder(Order order);

    Order actualizarOrder(Integer id, Order orderActualizada);

    void eliminarOrder(Integer id);
}
