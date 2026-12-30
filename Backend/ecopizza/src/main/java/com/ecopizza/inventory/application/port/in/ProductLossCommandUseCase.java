package com.ecopizza.inventory.application.port.in;

import com.ecopizza.inventory.application.dto.OrderLossCreateDTO;
import com.ecopizza.inventory.application.dto.ProductLossCreateDTO;
import com.ecopizza.inventory.application.dto.ProductLossDTO;
import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.ordering.domain.model.Order;

import java.util.List;

public interface ProductLossCommandUseCase {

    ProductLossDTO createLoss(ProductLossCreateDTO req, Integer userId);

    ProductLossDTO updateLoss(Integer id, ProductLossCreateDTO req);

    void deleteLoss(Integer id, boolean restoreStock, Integer userId);

    List<ProductLoss> recordCancelledOrderLoss(Order order, Integer userId);

    List<ProductLossDTO> createLossesFromOrder(OrderLossCreateDTO req, Integer userId);
}
