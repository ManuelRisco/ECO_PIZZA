package com.ecopizza.billing.application.port.out;

import com.ecopizza.ordering.application.dto.OrderCompleteDTO;

import java.util.List;

public interface BillingSequencePort {

    int determineNextBoletaNumero();

    int determineNextFacturaNumero(String serie);

    int determineNextNotaCreditoNumero(String serie);

    List<OrderCompleteDTO.OrderItemCompleteDTO> loadOrderItemsForReceipt(Integer orderId);
}
