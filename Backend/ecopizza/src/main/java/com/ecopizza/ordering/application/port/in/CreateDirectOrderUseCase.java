package com.ecopizza.ordering.application.port.in;

import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.application.dto.OrderDTO;

public interface CreateDirectOrderUseCase {

    OrderDTO createDirectOrder(OrderDTO orderDTO, Integer currentUserId, boolean isAdmin);

    OrderDTO checkoutAndNotify(CheckoutRequestDTO req);
}
