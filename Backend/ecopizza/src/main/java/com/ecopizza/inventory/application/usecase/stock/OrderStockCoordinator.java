package com.ecopizza.inventory.application.usecase.stock;

import com.ecopizza.inventory.application.port.in.OrderStockUseCase;
import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.domain.model.Order;

import java.math.BigDecimal;
import java.util.List;

public class OrderStockCoordinator implements OrderStockUseCase {

    private final DeductOrderStockHandler deductOrderStockHandler;
    private final RestoreOrderStockHandler restoreOrderStockHandler;
    private final CatalogCacheEvictionSupport cacheEvictionSupport;

    public OrderStockCoordinator(DeductOrderStockHandler deductOrderStockHandler,
                                 RestoreOrderStockHandler restoreOrderStockHandler,
                                 CatalogCacheEvictionSupport cacheEvictionSupport) {
        this.deductOrderStockHandler = deductOrderStockHandler;
        this.restoreOrderStockHandler = restoreOrderStockHandler;
        this.cacheEvictionSupport = cacheEvictionSupport;
    }

    @Override
    public List<BigDecimal> deductCheckoutStockAndCalculateUnitCosts(
            List<CheckoutRequestDTO.CheckoutItemDTO> items,
            Integer orderId,
            Integer userId) {
        return deductOrderStockHandler.deductCheckoutStockAndCalculateUnitCosts(items, orderId, userId);
    }

    @Override
    public void returnOrderStock(Order order, Integer userId) {
        restoreOrderStockHandler.returnOrderStock(order, userId);
    }

    @Override
    public void evictCatalogCaches() {
        cacheEvictionSupport.evictAndNotify();
    }
}
