package com.ecopizza.ordering.application.port.out;

import com.ecopizza.ordering.application.dto.OrderCompleteDTO;

import java.util.List;
import java.util.Optional;

public interface OrderReadPort {

    List<OrderCompleteDTO> findCompleteOrders(Integer userIdOrNull, int limit);

    Optional<OrderCompleteDTO> findCompleteOrderById(Integer orderId);

    List<OrderCompleteDTO.OrderItemCompleteDTO> findCompleteOrderItems(Integer orderId);
}
