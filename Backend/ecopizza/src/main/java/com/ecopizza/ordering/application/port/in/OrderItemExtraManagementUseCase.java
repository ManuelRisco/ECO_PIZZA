package com.ecopizza.ordering.application.port.in;

import com.ecopizza.ordering.domain.model.OrderItemExtra;

import java.util.List;
import java.util.Optional;

public interface OrderItemExtraManagementUseCase {

    List<OrderItemExtra> listarTodos();

    List<OrderItemExtra> obtenerPorOrderItemId(Integer orderItemId);

    Optional<OrderItemExtra> obtenerPorId(Integer id);

    OrderItemExtra crearOrderItemExtra(OrderItemExtra orderItemExtra);

    void eliminarPorOrderItemId(Integer orderItemId);

    void eliminar(Integer id);
}
