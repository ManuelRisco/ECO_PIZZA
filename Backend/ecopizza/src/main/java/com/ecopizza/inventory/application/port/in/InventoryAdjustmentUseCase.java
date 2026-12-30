package com.ecopizza.inventory.application.port.in;

import com.ecopizza.inventory.application.dto.StockMovementDTO;
import com.ecopizza.inventory.application.dto.StockOperationRequestDTO;

public interface InventoryAdjustmentUseCase {

    StockMovementDTO restock(StockOperationRequestDTO req, Integer userId);

    StockMovementDTO adjustStock(StockOperationRequestDTO req, Integer userId);
}
