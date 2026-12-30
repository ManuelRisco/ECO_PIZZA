package com.ecopizza.inventory.application.usecase.stock;

import com.ecopizza.inventory.application.dto.StockMovementDTO;
import com.ecopizza.inventory.application.dto.StockOperationRequestDTO;
import com.ecopizza.inventory.application.port.in.InventoryAdjustmentUseCase;
import com.ecopizza.inventory.application.port.out.InventoryCatalogPort;
import com.ecopizza.inventory.domain.model.StockMovement;
import com.ecopizza.inventory.domain.port.out.StockMovementRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.ResourceNotFoundException;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class AdjustInventoryStockUseCaseImpl implements InventoryAdjustmentUseCase {

    private final InventoryCatalogPort catalogPort;
    private final StockMovementRepositoryPort stockMovementRepositoryPort;
    private final QueryInventoryUseCaseImpl queryInventoryUseCase;
    private final CatalogCacheEvictionSupport cacheEvictionSupport;
    private final TransactionPort transactionPort;

    public AdjustInventoryStockUseCaseImpl(InventoryCatalogPort catalogPort,
                                           StockMovementRepositoryPort stockMovementRepositoryPort,
                                           QueryInventoryUseCaseImpl queryInventoryUseCase,
                                           CatalogCacheEvictionSupport cacheEvictionSupport,
                                           TransactionPort transactionPort) {
        this.catalogPort = catalogPort;
        this.stockMovementRepositoryPort = stockMovementRepositoryPort;
        this.queryInventoryUseCase = queryInventoryUseCase;
        this.cacheEvictionSupport = cacheEvictionSupport;
        this.transactionPort = transactionPort;
    }

    @Override
    public StockMovementDTO restock(StockOperationRequestDTO req, Integer userId) {
        return applyOperation(req, userId, true);
    }

    @Override
    public StockMovementDTO adjustStock(StockOperationRequestDTO req, Integer userId) {
        return applyOperation(req, userId, false);
    }

    private StockMovementDTO applyOperation(StockOperationRequestDTO req, Integer userId, boolean restockMode) {
        if (req == null || req.getItemType() == null || req.getItemId() == null || req.getQuantity() == null) {
            throw new BadRequestException("Debe especificar itemType, itemId y quantity.");
        }
        if (restockMode && req.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("La cantidad a reabastecer debe ser mayor a cero.");
        }
        if (!restockMode && req.getQuantity().compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("El nuevo stock f\u00edsico no puede ser negativo.");
        }

        StockMovement saved = transactionPort.executeInTransaction(() -> {
            String defaultReason = restockMode ? "Reabastecimiento de stock" : "Ajuste f\u00edsico de inventario";
            String reason = req.getReason() != null && !req.getReason().isBlank()
                    ? req.getReason().trim()
                    : defaultReason;
            StockMovement sm = StockMovement.purchaseOrAdjust(
                    restockMode ? StockMovement.MovementType.PURCHASE : StockMovement.MovementType.ADJUSTMENT,
                    restockMode ? "MANUAL_RESTOCK" : "MANUAL_ADJUST",
                    reason,
                    userId);

            if ("INGREDIENT".equalsIgnoreCase(req.getItemType())) {
                applyIngredientOperation(req, sm, restockMode);
            } else if ("EXTRA".equalsIgnoreCase(req.getItemType())) {
                applyExtraOperation(req, sm, restockMode);
            } else if ("SIZE".equalsIgnoreCase(req.getItemType())) {
                applySizeOperation(req, sm, restockMode);
            } else {
                throw new BadRequestException("Tipo de \u00edtem inv\u00e1lido. Use INGREDIENT, EXTRA o SIZE.");
            }
            return stockMovementRepositoryPort.save(sm);
        });

        cacheEvictionSupport.evictAndNotify();
        return queryInventoryUseCase.enrichSingleMovement(saved);
    }

    private void applyIngredientOperation(StockOperationRequestDTO req, StockMovement sm, boolean restockMode) {
        InventoryCatalogPort.IngredientStock ing = catalogPort.findIngredientById(req.getItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Ingrediente no encontrado"));
        BigDecimal prev = ing.stockQuantity() != null ? ing.stockQuantity() : BigDecimal.ZERO;
        BigDecimal next = restockMode
                ? prev.add(req.getQuantity()).setScale(2, RoundingMode.HALF_UP)
                : req.getQuantity().setScale(2, RoundingMode.HALF_UP);
        BigDecimal movQty = restockMode
                ? req.getQuantity().setScale(2, RoundingMode.HALF_UP)
                : next.subtract(prev);
        BigDecimal costBasis = restockMode ? req.getQuantity() : movQty.abs();

        BigDecimal newUnitCost = (req.getUnitCost() != null && req.getUnitCost().compareTo(BigDecimal.ZERO) >= 0)
                ? req.getUnitCost()
                : null;
        BigDecimal newMinStock = (req.getMinStock() != null && req.getMinStock().compareTo(BigDecimal.ZERO) >= 0)
                ? req.getMinStock()
                : null;
        catalogPort.updateIngredientStock(ing.id(), next, newUnitCost, newMinStock);

        BigDecimal effectiveUnitCost = newUnitCost != null
                ? newUnitCost
                : (ing.unitCost() != null ? ing.unitCost() : BigDecimal.ZERO);
        sm.setItemType(StockMovement.ItemType.INGREDIENT);
        sm.setIngredientId(ing.id());
        sm.setQuantity(movQty);
        sm.setPreviousStock(prev);
        sm.setNewStock(next);
        sm.setUnitCost(effectiveUnitCost);
        sm.setTotalCost(costBasis.multiply(effectiveUnitCost).setScale(2, RoundingMode.HALF_UP));
    }

    private void applyExtraOperation(StockOperationRequestDTO req, StockMovement sm, boolean restockMode) {
        InventoryCatalogPort.ExtraStock ext = catalogPort.findExtraById(req.getItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Extra no encontrado"));
        int inputUnits = req.getQuantity().setScale(0, RoundingMode.HALF_UP).intValue();
        if (restockMode && inputUnits <= 0) {
            throw new BadRequestException("La cantidad para extras debe ser al menos 1 unidad entera.");
        }
        int prevInt = ext.stockQuantity();
        int nextInt = restockMode ? prevInt + inputUnits : inputUnits;
        int diffInt = restockMode ? inputUnits : (nextInt - prevInt);

        BigDecimal newUnitCost = (req.getUnitCost() != null && req.getUnitCost().compareTo(BigDecimal.ZERO) >= 0)
                ? req.getUnitCost().setScale(2, RoundingMode.HALF_UP)
                : null;
        Integer newMinStock = (req.getMinStock() != null && req.getMinStock().compareTo(BigDecimal.ZERO) >= 0)
                ? req.getMinStock().setScale(0, RoundingMode.HALF_UP).intValue()
                : null;
        catalogPort.updateExtraStock(ext.id(), nextInt, newUnitCost, newMinStock);

        BigDecimal effectiveUnitCost = newUnitCost != null
                ? newUnitCost
                : (ext.unitCost() != null ? ext.unitCost() : BigDecimal.ZERO);
        sm.setItemType(StockMovement.ItemType.EXTRA);
        sm.setExtraId(ext.id());
        sm.setQuantity(BigDecimal.valueOf(diffInt));
        sm.setPreviousStock(BigDecimal.valueOf(prevInt));
        sm.setNewStock(BigDecimal.valueOf(nextInt));
        sm.setUnitCost(effectiveUnitCost);
        sm.setTotalCost(BigDecimal.valueOf(Math.abs(diffInt)).multiply(effectiveUnitCost).setScale(2, RoundingMode.HALF_UP));
    }

    private void applySizeOperation(StockOperationRequestDTO req, StockMovement sm, boolean restockMode) {
        InventoryCatalogPort.SizeStock sz = catalogPort.findSizeById(req.getItemId())
                .orElseThrow(() -> new ResourceNotFoundException("Tama\u00f1o no encontrado"));
        int inputUnits = req.getQuantity().setScale(0, RoundingMode.HALF_UP).intValue();
        if (restockMode && inputUnits <= 0) {
            throw new BadRequestException("La cantidad para masa/tama\u00f1o debe ser al menos 1 unidad entera.");
        }
        int prevInt = sz.stockQuantity();
        int nextInt = restockMode ? prevInt + inputUnits : inputUnits;
        int diffInt = restockMode ? inputUnits : (nextInt - prevInt);

        Integer newMinStock = (req.getMinStock() != null && req.getMinStock().compareTo(BigDecimal.ZERO) >= 0)
                ? req.getMinStock().setScale(0, RoundingMode.HALF_UP).intValue()
                : null;
        catalogPort.updateSizeStock(sz.id(), nextInt, newMinStock);

        sm.setItemType(StockMovement.ItemType.SIZE);
        sm.setSizeId(sz.id());
        sm.setQuantity(BigDecimal.valueOf(diffInt));
        sm.setPreviousStock(BigDecimal.valueOf(prevInt));
        sm.setNewStock(BigDecimal.valueOf(nextInt));
        sm.setUnitCost(BigDecimal.ZERO);
        sm.setTotalCost(BigDecimal.ZERO);
    }
}
