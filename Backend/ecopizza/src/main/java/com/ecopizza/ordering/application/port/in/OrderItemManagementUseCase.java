package com.ecopizza.ordering.application.port.in;

import com.ecopizza.ordering.application.dto.OrderItemDTO;
import com.ecopizza.ordering.domain.model.OrderItem;

import java.util.List;
import java.util.Optional;

public interface OrderItemManagementUseCase {

    List<OrderItem> listarOrderItems();

    Optional<OrderItem> obtenerPorId(Integer id);

    List<OrderItem> obtenerPorOrderId(Integer orderId);

    OrderItem crearOrderItem(OrderItem orderItem);

    OrderItem crearOrderItemCalculado(OrderItemDTO dto);

    OrderItem actualizarOrderItem(Integer id, OrderItem orderItem);

    OrderItem actualizarOrderItemCalculado(Integer id, OrderItemDTO dto);

    void eliminarOrderItem(Integer id);
}
