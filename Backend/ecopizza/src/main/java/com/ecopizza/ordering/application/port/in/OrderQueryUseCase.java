package com.ecopizza.ordering.application.port.in;

import com.ecopizza.ordering.application.dto.OrderCompleteDTO;

import java.util.List;

public interface OrderQueryUseCase {

    List<OrderCompleteDTO> listCompleteOrders(Integer userIdOrNull, int limit);

    List<OrderCompleteDTO.OrderItemCompleteDTO> getCompleteOrderItems(Integer orderId);
}
