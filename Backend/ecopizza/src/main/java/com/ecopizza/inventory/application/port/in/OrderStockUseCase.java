package com.ecopizza.inventory.application.port.in;

import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.domain.model.Order;

import java.math.BigDecimal;
import java.util.List;

public interface OrderStockUseCase {

    List<BigDecimal> deductCheckoutStockAndCalculateUnitCosts(
            List<CheckoutRequestDTO.CheckoutItemDTO> items,
            Integer orderId,
            Integer userId);

    void returnOrderStock(Order order, Integer userId);

    void evictCatalogCaches();
}
