package com.ecopizza.ordering.application.port.in;

import com.ecopizza.ordering.application.dto.OrderDTO;

public interface ChangeOrderStatusUseCase {

    OrderDTO changeOrderStatus(Integer orderId, String newStatus, Integer actorUserId);
}
