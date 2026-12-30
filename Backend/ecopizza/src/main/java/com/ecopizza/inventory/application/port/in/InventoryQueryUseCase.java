package com.ecopizza.inventory.application.port.in;

import com.ecopizza.inventory.application.dto.InventorySummaryDTO;
import com.ecopizza.inventory.application.dto.StockMovementDTO;

import java.util.List;

public interface InventoryQueryUseCase {

    InventorySummaryDTO getSummary();

    List<InventorySummaryDTO.AlertItemDTO> getAlerts();

    List<StockMovementDTO> getMovements(String itemType, String movementType, Integer limit);
}
