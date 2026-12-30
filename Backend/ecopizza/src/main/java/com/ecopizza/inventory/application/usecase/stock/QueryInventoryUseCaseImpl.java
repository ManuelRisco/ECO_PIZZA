package com.ecopizza.inventory.application.usecase.stock;

import com.ecopizza.inventory.application.dto.InventorySummaryDTO;
import com.ecopizza.inventory.application.dto.StockMovementDTO;
import com.ecopizza.inventory.application.port.in.InventoryQueryUseCase;
import com.ecopizza.inventory.application.port.out.InventoryCatalogPort;
import com.ecopizza.inventory.application.port.out.InventoryUserLookupPort;
import com.ecopizza.inventory.domain.model.StockMovement;
import com.ecopizza.inventory.domain.port.out.StockMovementRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class QueryInventoryUseCaseImpl implements InventoryQueryUseCase {

    private final InventoryCatalogPort catalogPort;
    private final StockMovementRepositoryPort stockMovementRepositoryPort;
    private final InventoryUserLookupPort userLookupPort;
    private final TransactionPort transactionPort;

    public QueryInventoryUseCaseImpl(InventoryCatalogPort catalogPort,
                                     StockMovementRepositoryPort stockMovementRepositoryPort,
                                     InventoryUserLookupPort userLookupPort,
                                     TransactionPort transactionPort) {
        this.catalogPort = catalogPort;
        this.stockMovementRepositoryPort = stockMovementRepositoryPort;
        this.userLookupPort = userLookupPort;
        this.transactionPort = transactionPort;
    }

    @Override
    public InventorySummaryDTO getSummary() {
        return transactionPort.executeReadOnly(() -> {
            List<InventoryCatalogPort.IngredientStock> ingredients = catalogPort.findActiveIngredients();
            List<InventoryCatalogPort.ExtraStock> extras = catalogPort.findActiveExtrasOrdered();

            BigDecimal ingValue = BigDecimal.ZERO;
            BigDecimal extValue = BigDecimal.ZERO;
            int lowStock = 0;
            int outOfStock = 0;
            List<InventorySummaryDTO.AlertItemDTO> alerts = new ArrayList<>();

            for (InventoryCatalogPort.IngredientStock ing : ingredients) {
                BigDecimal stock = ing.stockQuantity() != null ? ing.stockQuantity() : BigDecimal.ZERO;
                BigDecimal min = ing.minStock() != null ? ing.minStock() : BigDecimal.ZERO;
                BigDecimal cost = ing.unitCost() != null ? ing.unitCost() : BigDecimal.ZERO;
                ingValue = ingValue.add(stock.multiply(cost));

                if (stock.compareTo(BigDecimal.ZERO) <= 0) {
                    outOfStock++;
                    alerts.add(buildAlert("INGREDIENT", ing.id(), ing.name(), ing.unit(), stock, min, cost, "OUT_OF_STOCK"));
                } else if (stock.compareTo(min) <= 0) {
                    lowStock++;
                    alerts.add(buildAlert("INGREDIENT", ing.id(), ing.name(), ing.unit(), stock, min, cost, "LOW_STOCK"));
                }
            }

            for (InventoryCatalogPort.ExtraStock ext : extras) {
                BigDecimal stock = BigDecimal.valueOf(ext.stockQuantity());
                BigDecimal min = BigDecimal.valueOf(ext.minStock());
                BigDecimal cost = ext.unitCost() != null ? ext.unitCost() : BigDecimal.ZERO;
                extValue = extValue.add(stock.multiply(cost));

                if (ext.stockQuantity() <= 0) {
                    outOfStock++;
                    alerts.add(buildAlert("EXTRA", ext.id(), ext.name(), "und", stock, min, cost, "OUT_OF_STOCK"));
                } else if (ext.stockQuantity() <= ext.minStock()) {
                    lowStock++;
                    alerts.add(buildAlert("EXTRA", ext.id(), ext.name(), "und", stock, min, cost, "LOW_STOCK"));
                }
            }

            for (InventoryCatalogPort.SizeStock sz : catalogPort.findActiveSizes()) {
                BigDecimal stock = BigDecimal.valueOf(sz.stockQuantity());
                BigDecimal min = BigDecimal.valueOf(sz.minStock());

                if (sz.stockQuantity() <= 0) {
                    outOfStock++;
                    alerts.add(buildAlert("SIZE", sz.id(), "Masa " + sz.name(), "und", stock, min, BigDecimal.ZERO, "OUT_OF_STOCK"));
                } else if (sz.stockQuantity() <= sz.minStock()) {
                    lowStock++;
                    alerts.add(buildAlert("SIZE", sz.id(), "Masa " + sz.name(), "und", stock, min, BigDecimal.ZERO, "LOW_STOCK"));
                }
            }

            alerts.sort(Comparator.comparing((InventorySummaryDTO.AlertItemDTO a) -> !"OUT_OF_STOCK".equals(a.getStatus()))
                    .thenComparing(InventorySummaryDTO.AlertItemDTO::getName));

            InventorySummaryDTO summary = new InventorySummaryDTO();
            summary.setIngredientsInventoryValue(ingValue.setScale(2, RoundingMode.HALF_UP));
            summary.setExtrasInventoryValue(extValue.setScale(2, RoundingMode.HALF_UP));
            summary.setTotalInventoryValue(ingValue.add(extValue).setScale(2, RoundingMode.HALF_UP));
            summary.setTotalIngredients(ingredients.size());
            summary.setTotalExtras(extras.size());
            summary.setLowStockCount(lowStock);
            summary.setOutOfStockCount(outOfStock);
            summary.setAlerts(alerts);
            return summary;
        });
    }

    @Override
    public List<InventorySummaryDTO.AlertItemDTO> getAlerts() {
        return getSummary().getAlerts();
    }

    @Override
    public List<StockMovementDTO> getMovements(String itemType, String movementType, Integer limit) {
        return transactionPort.executeReadOnly(() -> {
            List<StockMovement> movements = stockMovementRepositoryPort.findTop200ByOrderByCreatedAtDesc();

            Map<Integer, InventoryCatalogPort.IngredientStock> ingMap = catalogPort.findAllIngredients().stream()
                    .collect(Collectors.toMap(InventoryCatalogPort.IngredientStock::id, Function.identity(), (a, b) -> a));
            Map<Integer, InventoryCatalogPort.ExtraStock> extMap = catalogPort.findAllExtras().stream()
                    .collect(Collectors.toMap(InventoryCatalogPort.ExtraStock::id, Function.identity(), (a, b) -> a));
            Map<Integer, InventoryCatalogPort.SizeStock> sizeMap = catalogPort.findAllSizes().stream()
                    .collect(Collectors.toMap(InventoryCatalogPort.SizeStock::id, Function.identity(), (a, b) -> a));
            Map<Integer, String> userMap = userLookupPort.findAllUserDisplayNames();

            int maxRows = (limit != null && limit > 0) ? Math.min(limit, 500) : 200;

            return movements.stream()
                    .filter(m -> itemType == null || itemType.isBlank()
                            || m.getItemType().name().equalsIgnoreCase(itemType))
                    .filter(m -> movementType == null || movementType.isBlank()
                            || m.getMovementType().name().equalsIgnoreCase(movementType))
                    .limit(maxRows)
                    .map(m -> toMovementDto(m, ingMap, extMap, sizeMap, userMap))
                    .toList();
        });
    }

    StockMovementDTO enrichSingleMovement(StockMovement sm) {
        StockMovementDTO dto = new StockMovementDTO(sm);
        if (sm.getIngredientId() != null) {
            catalogPort.findIngredientById(sm.getIngredientId()).ifPresent(ing -> {
                dto.setItemName(ing.name());
                dto.setUnit(ing.unit());
            });
        } else if (sm.getExtraId() != null) {
            catalogPort.findExtraById(sm.getExtraId()).ifPresent(ext -> {
                dto.setItemName(ext.name());
                dto.setUnit("und");
            });
        } else if (sm.getSizeId() != null) {
            catalogPort.findSizeById(sm.getSizeId()).ifPresent(sz -> {
                dto.setItemName("Masa " + sz.name());
                dto.setUnit("und");
            });
        }
        if (sm.getUserId() != null) {
            userLookupPort.findUserDisplayName(sm.getUserId()).ifPresent(dto::setUserName);
        }
        return dto;
    }

    private InventorySummaryDTO.AlertItemDTO buildAlert(String itemType, Integer itemId, String name, String unit,
                                                        BigDecimal stock, BigDecimal min, BigDecimal cost, String status) {
        InventorySummaryDTO.AlertItemDTO alert = new InventorySummaryDTO.AlertItemDTO();
        alert.setItemType(itemType);
        alert.setItemId(itemId);
        alert.setName(name);
        alert.setUnit(unit != null ? unit : "g");
        alert.setStockQuantity(stock);
        alert.setMinStock(min);
        alert.setUnitCost(cost);
        alert.setStatus(status);
        return alert;
    }

    private StockMovementDTO toMovementDto(StockMovement sm,
                                           Map<Integer, InventoryCatalogPort.IngredientStock> ingMap,
                                           Map<Integer, InventoryCatalogPort.ExtraStock> extMap,
                                           Map<Integer, InventoryCatalogPort.SizeStock> sizeMap,
                                           Map<Integer, String> userMap) {
        StockMovementDTO dto = new StockMovementDTO(sm);
        if (sm.getIngredientId() != null) {
            InventoryCatalogPort.IngredientStock ing = ingMap.get(sm.getIngredientId());
            dto.setItemName(ing != null ? ing.name() : "Ingrediente #" + sm.getIngredientId());
            dto.setUnit(ing != null ? ing.unit() : "g");
        } else if (sm.getExtraId() != null) {
            InventoryCatalogPort.ExtraStock ext = extMap.get(sm.getExtraId());
            dto.setItemName(ext != null ? ext.name() : "Extra #" + sm.getExtraId());
            dto.setUnit("und");
        } else if (sm.getSizeId() != null) {
            InventoryCatalogPort.SizeStock sz = sizeMap != null ? sizeMap.get(sm.getSizeId()) : null;
            dto.setItemName(sz != null ? "Masa " + sz.name() : "Tama\u00f1o #" + sm.getSizeId());
            dto.setUnit("und");
        }
        if (sm.getUserId() != null) {
            dto.setUserName(userMap.getOrDefault(sm.getUserId(), "Usuario #" + sm.getUserId()));
        }
        return dto;
    }
}
