package com.ecopizza.ordering.application.usecase.query;

import com.ecopizza.ordering.application.dto.OrderCompleteDTO;
import com.ecopizza.ordering.application.port.in.OrderQueryUseCase;
import com.ecopizza.ordering.application.port.out.OrderReadPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.util.List;

public class OrderQueryUseCaseImpl implements OrderQueryUseCase {

    private final OrderReadPort orderReadPort;
    private final TransactionPort transactionPort;

    public OrderQueryUseCaseImpl(OrderReadPort orderReadPort, TransactionPort transactionPort) {
        this.orderReadPort = orderReadPort;
        this.transactionPort = transactionPort;
    }

    @Override
    public List<OrderCompleteDTO> listCompleteOrders(Integer userIdOrNull, int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 5000));
        return transactionPort.executeReadOnly(() -> orderReadPort.findCompleteOrders(userIdOrNull, safeLimit));
    }

    @Override
    public List<OrderCompleteDTO.OrderItemCompleteDTO> getCompleteOrderItems(Integer orderId) {
        return transactionPort.executeReadOnly(() -> orderReadPort.findCompleteOrderItems(orderId));
    }
}
