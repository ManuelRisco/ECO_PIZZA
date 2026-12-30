package com.ecopizza.inventory.application.usecase.loss;

import com.ecopizza.inventory.application.dto.OrderLossCreateDTO;
import com.ecopizza.inventory.application.dto.ProductLossCreateDTO;
import com.ecopizza.inventory.application.dto.ProductLossDTO;
import com.ecopizza.inventory.application.port.in.ProductLossCommandUseCase;
import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.ordering.domain.model.Order;

import java.util.List;

public class ProductLossCoordinator implements ProductLossCommandUseCase {

    private final ManageDirectLossHandler directLossHandler;
    private final ManageOrderLossHandler orderLossHandler;

    public ProductLossCoordinator(ManageDirectLossHandler directLossHandler,
                                  ManageOrderLossHandler orderLossHandler) {
        this.directLossHandler = directLossHandler;
        this.orderLossHandler = orderLossHandler;
    }

    @Override
    public ProductLossDTO createLoss(ProductLossCreateDTO req, Integer userId) {
        return directLossHandler.createLoss(req, userId);
    }

    @Override
    public ProductLossDTO updateLoss(Integer id, ProductLossCreateDTO req) {
        return directLossHandler.updateLoss(id, req);
    }

    @Override
    public void deleteLoss(Integer id, boolean restoreStock, Integer userId) {
        directLossHandler.deleteLoss(id, restoreStock, userId);
    }

    @Override
    public List<ProductLoss> recordCancelledOrderLoss(Order order, Integer userId) {
        return orderLossHandler.recordCancelledOrderLoss(order, userId);
    }

    @Override
    public List<ProductLossDTO> createLossesFromOrder(OrderLossCreateDTO req, Integer userId) {
        return orderLossHandler.createLossesFromOrder(req, userId);
    }
}
