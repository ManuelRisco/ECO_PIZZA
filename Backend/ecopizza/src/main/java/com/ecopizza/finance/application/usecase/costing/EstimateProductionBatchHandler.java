package com.ecopizza.finance.application.usecase.costing;

import com.ecopizza.finance.application.dto.ProductionEstimateRequestDTO;
import com.ecopizza.finance.application.dto.ProductionEstimateResponseDTO;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.ExtraCatalogItem;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.IngredientCatalogItem;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.PizzaCatalogItem;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.PizzaRecipeItemSnapshot;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort.SizeCatalogItem;
import com.ecopizza.finance.domain.model.CatalogItemEconomics;
import com.ecopizza.finance.domain.model.MaterialStockAssessment;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.ResourceNotFoundException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public class EstimateProductionBatchHandler {

    private final ProductionCatalogReadPort catalogReadPort;

    public EstimateProductionBatchHandler(ProductionCatalogReadPort catalogReadPort) {
        this.catalogReadPort = catalogReadPort;
    }

    public ProductionEstimateResponseDTO estimateBatch(ProductionEstimateRequestDTO req) {
        if (req == null || req.getItems() == null || req.getItems().isEmpty()) {
            throw new BadRequestException("Debe agregar al menos un producto para estimar el lote de producción.");
        }

        Map<Integer, IngredientCatalogItem> ingMap = catalogReadPort.findAllIngredients().stream()
                .collect(Collectors.toMap(IngredientCatalogItem::id, Function.identity(), (a, b) -> a));
        Map<Integer, BigDecimal> requiredIngredients = new LinkedHashMap<>();
        Map<Integer, Integer> requiredExtras = new LinkedHashMap<>();
        Map<Integer, Integer> requiredSizes = new LinkedHashMap<>();
        Map<Integer, ExtraCatalogItem> loadedExtras = new HashMap<>();
        Map<Integer, SizeCatalogItem> loadedSizes = new HashMap<>();

        List<ProductionEstimateResponseDTO.BatchLineEstimateDTO> lines = new ArrayList<>();
        int totalUnits = 0;
        BigDecimal totalDirectCost = BigDecimal.ZERO;
        BigDecimal totalRevenue = BigDecimal.ZERO;

        for (ProductionEstimateRequestDTO.BatchItemRequest item : req.getItems()) {
            if (item.getQuantity() == null || item.getQuantity() <= 0) {
                throw new BadRequestException("La cantidad de cada ítem del lote debe ser mayor a cero.");
            }
            int qty = item.getQuantity();
            BigDecimal qtyDec = BigDecimal.valueOf(qty);
            totalUnits += qty;

            if ("PIZZA".equalsIgnoreCase(item.getItemType())) {
                PizzaCatalogItem pizza = catalogReadPort.findPizzaById(item.getPizzaId())
                        .orElseThrow(() -> new ResourceNotFoundException("Pizza no encontrada: " + item.getPizzaId()));
                SizeCatalogItem size = item.getSizeId() != null
                        ? loadedSizes.computeIfAbsent(item.getSizeId(), id -> catalogReadPort.findSizeById(id)
                        .orElseThrow(() -> new ResourceNotFoundException("Tamaño no encontrado: " + id)))
                        : null;

                if (size != null) {
                    requiredSizes.merge(size.id(), qty, Integer::sum);
                }

                BigDecimal multiplier = size != null
                        ? CatalogItemEconomics.effectiveMultiplier(size.recipeMultiplier())
                        : BigDecimal.ONE;
                BigDecimal unitSalePrice = CatalogItemEconomics.calculateSalePrice(
                        pizza.price(), size != null ? size.extraCost() : BigDecimal.ZERO);
                BigDecimal unitCost = BigDecimal.ZERO;

                for (PizzaRecipeItemSnapshot pi : catalogReadPort.findRecipeByPizzaId(pizza.id())) {
                    Integer ingId = pi.ingredientId();
                    if (ingId == null) continue;
                    IngredientCatalogItem ing = ingMap.get(ingId);
                    if (ing == null) continue;
                    BigDecimal perUnitQty = CatalogItemEconomics.effectiveBaseQuantity(pi.quantity()).multiply(multiplier);
                    requiredIngredients.merge(ingId, perUnitQty.multiply(qtyDec), BigDecimal::add);
                    unitCost = unitCost.add(perUnitQty.multiply(ing.unitCost()));
                }

                if (item.getExtraIngredientIds() != null) {
                    for (Integer extraIngId : item.getExtraIngredientIds()) {
                        IngredientCatalogItem ing = ingMap.get(extraIngId);
                        if (ing == null) continue;
                        BigDecimal portion = ing.extraPortionQuantity() != null
                                ? ing.extraPortionQuantity()
                                : CatalogItemEconomics.DEFAULT_RECIPE_QTY;
                        requiredIngredients.merge(extraIngId, portion.multiply(qtyDec), BigDecimal::add);
                        unitCost = unitCost.add(portion.multiply(ing.unitCost()));
                        if (ing.extraCost() != null) {
                            unitSalePrice = unitSalePrice.add(ing.extraCost());
                        }
                    }
                }

                ProductionEstimateResponseDTO.BatchLineEstimateDTO lineDto = buildLineEstimate(
                        "PIZZA",
                        size != null ? pizza.name() + " (" + size.name() + ")" : pizza.name(),
                        qty,
                        qtyDec,
                        unitCost,
                        unitSalePrice
                );
                lines.add(lineDto);
                totalDirectCost = totalDirectCost.add(lineDto.getTotalDirectCost());
                totalRevenue = totalRevenue.add(lineDto.getProjectedRevenue());

            } else if ("EXTRA".equalsIgnoreCase(item.getItemType())) {
                ExtraCatalogItem extra = loadedExtras.computeIfAbsent(item.getExtraId(), id ->
                        catalogReadPort.findExtraById(id)
                                .orElseThrow(() -> new ResourceNotFoundException("Extra no encontrado: " + id)));
                requiredExtras.merge(extra.id(), qty, Integer::sum);

                ProductionEstimateResponseDTO.BatchLineEstimateDTO lineDto = buildLineEstimate(
                        "EXTRA",
                        extra.name(),
                        qty,
                        qtyDec,
                        extra.unitCost() != null ? extra.unitCost() : BigDecimal.ZERO,
                        extra.price() != null ? extra.price() : BigDecimal.ZERO
                );
                lines.add(lineDto);
                totalDirectCost = totalDirectCost.add(lineDto.getTotalDirectCost());
                totalRevenue = totalRevenue.add(lineDto.getProjectedRevenue());
            } else {
                throw new BadRequestException("itemType inválido en lote: " + item.getItemType());
            }
        }

        List<ProductionEstimateResponseDTO.MaterialRequirementDTO> materials = new ArrayList<>();
        BigDecimal totalMissingCost = BigDecimal.ZERO;
        boolean allSufficient = true;

        for (Map.Entry<Integer, BigDecimal> entry : requiredIngredients.entrySet()) {
            IngredientCatalogItem ing = ingMap.get(entry.getKey());
            if (ing == null) continue;
            MaterialStockAssessment assessment = MaterialStockAssessment.assess(
                    entry.getValue(), ing.stockQuantity(), ing.unitCost(), ing.available());
            if (!assessment.sufficient()) allSufficient = false;
            totalMissingCost = totalMissingCost.add(assessment.missingPurchaseCost());
            materials.add(toMaterialDto("INGREDIENT", ing.id(), ing.name(),
                    ing.unit() != null ? ing.unit() : "g", ing.unitCost(), assessment));
        }

        for (Map.Entry<Integer, Integer> entry : requiredExtras.entrySet()) {
            ExtraCatalogItem ext = loadedExtras.get(entry.getKey());
            if (ext == null) continue;
            BigDecimal uCost = ext.unitCost() != null ? ext.unitCost() : BigDecimal.ZERO;
            MaterialStockAssessment assessment = MaterialStockAssessment.assessIntegerUnits(
                    entry.getValue(), ext.stockQuantity(), uCost, ext.available());
            if (!assessment.sufficient()) allSufficient = false;
            totalMissingCost = totalMissingCost.add(assessment.missingPurchaseCost());
            materials.add(toMaterialDto("EXTRA", ext.id(), ext.name(), "und", uCost, assessment));
        }

        for (Map.Entry<Integer, Integer> entry : requiredSizes.entrySet()) {
            SizeCatalogItem sz = loadedSizes.get(entry.getKey());
            if (sz == null) continue;
            MaterialStockAssessment assessment = MaterialStockAssessment.assessIntegerUnits(
                    entry.getValue(), sz.stockQuantity(), BigDecimal.ZERO, true);
            if (!assessment.sufficient()) allSufficient = false;
            materials.add(toMaterialDto("SIZE", sz.id(), "Masa " + sz.name(), "und", BigDecimal.ZERO, assessment));
        }

        BigDecimal roundedTotalDirect = totalDirectCost.setScale(2, RoundingMode.HALF_UP);
        BigDecimal roundedTotalRevenue = totalRevenue.setScale(2, RoundingMode.HALF_UP);
        BigDecimal grossProfit = CatalogItemEconomics.calculateUnitProfit(roundedTotalRevenue, roundedTotalDirect);
        BigDecimal marginPercent = CatalogItemEconomics.calculateMarginPercent(grossProfit, roundedTotalRevenue);

        ProductionEstimateResponseDTO res = new ProductionEstimateResponseDTO();
        res.setTotalUnits(totalUnits);
        res.setTotalProductionCost(roundedTotalDirect);
        res.setProjectedRevenue(roundedTotalRevenue);
        res.setProjectedGrossProfit(grossProfit);
        res.setProjectedMarginPercent(marginPercent);
        res.setTotalMissingPurchaseCost(totalMissingCost.setScale(2, RoundingMode.HALF_UP));
        res.setCanProduceWithCurrentStock(allSufficient);
        res.setLines(lines);
        res.setMaterials(materials);
        return res;
    }

    private ProductionEstimateResponseDTO.BatchLineEstimateDTO buildLineEstimate(
            String itemType,
            String itemName,
            int qty,
            BigDecimal qtyDec,
            BigDecimal rawUnitCost,
            BigDecimal rawUnitSalePrice) {
        BigDecimal roundedUnitCost = rawUnitCost.setScale(2, RoundingMode.HALF_UP);
        BigDecimal lineCost = roundedUnitCost.multiply(qtyDec).setScale(2, RoundingMode.HALF_UP);
        BigDecimal roundedSale = rawUnitSalePrice.setScale(2, RoundingMode.HALF_UP);
        BigDecimal lineRevenue = roundedSale.multiply(qtyDec).setScale(2, RoundingMode.HALF_UP);
        BigDecimal lineProfit = CatalogItemEconomics.calculateUnitProfit(lineRevenue, lineCost);
        BigDecimal lineMargin = CatalogItemEconomics.calculateMarginPercent(lineProfit, lineRevenue);

        ProductionEstimateResponseDTO.BatchLineEstimateDTO lineDto = new ProductionEstimateResponseDTO.BatchLineEstimateDTO();
        lineDto.setItemType(itemType);
        lineDto.setItemName(itemName);
        lineDto.setQuantity(qty);
        lineDto.setUnitDirectCost(roundedUnitCost);
        lineDto.setTotalDirectCost(lineCost);
        lineDto.setUnitSalePrice(roundedSale);
        lineDto.setProjectedRevenue(lineRevenue);
        lineDto.setProjectedGrossProfit(lineProfit);
        lineDto.setProfitMargin(lineMargin);
        return lineDto;
    }

    private ProductionEstimateResponseDTO.MaterialRequirementDTO toMaterialDto(
            String itemType,
            Integer itemId,
            String name,
            String unit,
            BigDecimal unitCost,
            MaterialStockAssessment assessment) {
        ProductionEstimateResponseDTO.MaterialRequirementDTO mat = new ProductionEstimateResponseDTO.MaterialRequirementDTO();
        mat.setItemType(itemType);
        mat.setItemId(itemId);
        mat.setName(name);
        mat.setUnit(unit);
        mat.setUnitCost(unitCost);
        mat.setRequiredQuantity(assessment.requiredQuantity());
        mat.setAvailableStock(assessment.availableStock());
        mat.setMissingQuantity(assessment.missingQuantity());
        mat.setTotalDirectCost(assessment.directCost());
        mat.setMissingPurchaseCost(assessment.missingPurchaseCost());
        mat.setSufficient(assessment.sufficient());
        return mat;
    }
}
