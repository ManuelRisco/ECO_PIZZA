package com.ecopizza.ordering.application.port.in;

import com.ecopizza.ordering.domain.model.OrderTracking;

import java.util.List;
import java.util.Optional;

public interface OrderTrackingManagementUseCase {

    List<OrderTracking> listarOrderTrackings();

    Optional<OrderTracking> obtenerPorId(Integer id);

    List<OrderTracking> obtenerPorOrderId(Integer orderId);

    OrderTracking crearOrderTracking(OrderTracking orderTracking);

    void eliminarOrderTracking(Integer id);
}
