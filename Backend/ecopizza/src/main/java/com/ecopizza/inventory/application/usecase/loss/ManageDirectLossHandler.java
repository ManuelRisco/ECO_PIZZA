package com.ecopizza.inventory.application.usecase.loss;

import com.ecopizza.inventory.application.dto.ProductLossCreateDTO;
import com.ecopizza.inventory.application.dto.ProductLossDTO;
import com.ecopizza.inventory.application.port.in.OrderStockUseCase;
import com.ecopizza.inventory.application.port.out.InventoryCatalogPort;
import com.ecopizza.inventory.domain.model.ProductLoss;
import com.ecopizza.inventory.domain.model.StockMovement;
import com.ecopizza.inventory.domain.port.out.ProductLossRepositoryPort;
import com.ecopizza.inventory.domain.port.out.StockMovementRepositoryPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.ResourceNotFoundException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public class ManageDirectLossHandler {

    private final ProductLossRepositoryPort productLossRepositoryPort;
    private final InventoryCatalogPort catalogPort;
    private final StockMovementRepositoryPort stockMovementRepositoryPort;
    private final OrderStockUseCase orderStockUseCase;
    private final QueryProductLossUseCaseImpl queryProductLossUseCase;
    private final TransactionPort transactionPort;

    public ManageDirectLossHandler(ProductLossRepositoryPort productLossRepositoryPort,
                                   InventoryCatalogPort catalogPort,
                                   StockMovementRepositoryPort stockMovementRepositoryPort,
                                   OrderStockUseCase orderStockUseCase,
                                   QueryProductLossUseCaseImpl queryProductLossUseCase,
                                   TransactionPort transactionPort) {
        this.productLossRepositoryPort = productLossRepositoryPort;
        this.catalogPort = catalogPort;
        this.stockMovementRepositoryPort = stockMovementRepositoryPort;
        this.orderStockUseCase = orderStockUseCase;
        this.queryProductLossUseCase = queryProductLossUseCase;
        this.transactionPort = transactionPort;
    }

    public ProductLossDTO createLoss(ProductLossCreateDTO req, Integer userId) {
        if (req == null || req.getItemType() == null || req.getCategory() == null || req.getQuantity() == null) {
            throw new BadRequestException("Debe especificar itemType, category y quantity.");
        }
        if (req.getQuantity().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("La cantidad de p\u00e9rdida debe ser mayor a cero.");
        }

        ProductLoss.ItemType itemType = ProductLoss.ItemType.valueOf(req.getItemType().toUpperCase());
        ProductLoss.LossCategory category = ProductLoss.LossCategory.valueOf(req.getCategory().toUpperCase());
        boolean shouldDeduct = req.getDeductStock() == null || req.getDeductStock();

        record CreationOutcome(ProductLoss saved, boolean evicted) {}
        CreationOutcome outcome = transactionPort.executeInTransaction(() -> {
            ProductLoss loss = new ProductLoss();
            loss.setItemType(itemType);
            loss.setCategory(category);
            loss.setReason(req.getReason() != null ? req.getReason().trim() : null);
            loss.setReportedByUserId(userId);
            loss.setLossDate(req.getLossDate() != null ? req.getLossDate() : LocalDateTime.now());

            ProductLoss saved = switch (itemType) {
                case INGREDIENT -> createIngredientLoss(req, loss, shouldDeduct, userId);
                case EXTRA -> createExtraLoss(req, loss, shouldDeduct, userId);
                case SIZE -> createSizeLoss(req, loss, shouldDeduct, userId);
                case PIZZA -> createPizzaLoss(req, loss, shouldDeduct, userId);
            };
            return new CreationOutcome(saved, shouldDeduct);
        });

        if (outcome.evicted()) {
            orderStockUseCase.evictCatalogCaches();
        }
        return queryProductLossUseCase.enrichLoss(outcome.saved());
    }

    public ProductLossDTO updateLoss(Integer id, ProductLossCreateDTO req) {
        if (id == null || req == null) {
            throw new BadRequestException("Datos de actualizaci\u00f3n inv\u00e1lidos.");
        }
        ProductLoss saved = transactionPort.executeInTransaction(() -> {
            ProductLoss loss = productLossRepositoryPort.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Registro de p\u00e9rdida no encontrado"));
            loss.updateMetadata(req.getCategory(), req.getReason(), req.getLossDate());
            return productLossRepositoryPort.save(loss);
        });
        return queryProductLossUseCase.enrichLoss(saved);
    }

    public void deleteLoss(Integer id, boolean restoreStock, Integer userId) {
        boolean evicted = transactionPort.executeInTransaction(() -> {
            ProductLoss loss = productLossRepositoryPort.findById(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Registro de p\u00e9rdida no encontrado"));

            boolean didRestore = false;
            if (restoreStock && loss.canRevertManualStock()) {
                didRestore = revertManualLossStock(loss, userId);
            }
            productLossRepositoryPort.delete(loss);
            return didRestore;
        });

        if (evicted) {
            orderStockUseCase.evictCatalogCaches();
        }
    }

    private ProductLoss createIngredientLoss(ProductLossCreateDTO req, ProductLoss loss, boolean shouldDeduct, Integer userId) {
        if (req.getIngredientId() == null) {
            throw new BadRequestException("Debe especificar ingredientId para registrar merma de ingrediente.");
        }
        InventoryCatalogPort.IngredientStock ing = catalogPort.findIngredientById(req.getIngredientId())
                .orElseThrow(() -> new ResourceNotFoundException("Ingrediente no encontrado"));
        BigDecimal qty = req.getQuantity().setScale(2, RoundingMode.HALF_UP);
        BigDecimal uCost = ing.unitCost() != null ? ing.unitCost() : BigDecimal.ZERO;
        BigDecimal totalCost = qty.multiply(uCost).setScale(2, RoundingMode.HALF_UP);

        loss.setIngredientId(ing.id());
        loss.setItemName(ing.name());
        loss.setUnit(ing.unit() != null ? ing.unit() : "g");
        loss.setQuantity(qty);
        loss.setUnitCost(uCost);
        loss.setTotalLossCost(totalCost);

        if (shouldDeduct) {
            BigDecimal prev = ing.stockQuantity() != null ? ing.stockQuantity() : BigDecimal.ZERO;
            if (prev.compareTo(qty) < 0) {
                throw new BadRequestException(String.format(
                        "El stock actual de '%s' (%.2f %s) es menor que la merma reportada (%.2f %s).",
                        ing.name(), prev, ing.unit(), qty, ing.unit()));
            }
            BigDecimal next = prev.subtract(qty).setScale(2, RoundingMode.HALF_UP);
            catalogPort.updateIngredientStock(ing.id(), next, null, null);

            ProductLoss saved = productLossRepositoryPort.save(loss);
            stockMovementRepositoryPort.save(StockMovement.loss(
                    StockMovement.ItemType.INGREDIENT, ing.id(), null, null,
                    qty, prev, next, uCost, totalCost, saved.getId(), loss.getReason(), userId));
            return saved;
        }
        return productLossRepositoryPort.save(loss);
    }

    private ProductLoss createExtraLoss(ProductLossCreateDTO req, ProductLoss loss, boolean shouldDeduct, Integer userId) {
        if (req.getExtraId() == null) {
            throw new BadRequestException("Debe especificar extraId para registrar merma de extra.");
        }
        InventoryCatalogPort.ExtraStock ext = catalogPort.findExtraById(req.getExtraId())
                .orElseThrow(() -> new ResourceNotFoundException("Extra no encontrado"));
        int units = req.getQuantity().setScale(0, RoundingMode.HALF_UP).intValue();
        if (units <= 0) {
            throw new BadRequestException("La cantidad para un extra debe ser al menos 1 unidad.");
        }
        BigDecimal uCost = ext.unitCost() != null ? ext.unitCost() : BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.valueOf(units).multiply(uCost).setScale(2, RoundingMode.HALF_UP);

        loss.setExtraId(ext.id());
        loss.setItemName(ext.name());
        loss.setUnit("und");
        loss.setQuantity(BigDecimal.valueOf(units));
        loss.setUnitCost(uCost);
        loss.setTotalLossCost(totalCost);

        if (shouldDeduct) {
            int prev = ext.stockQuantity();
            if (prev < units) {
                throw new BadRequestException(String.format(
                        "El stock actual de '%s' (%d und) es menor que la merma reportada (%d und).",
                        ext.name(), prev, units));
            }
            int next = prev - units;
            catalogPort.updateExtraStock(ext.id(), next, null, null);

            ProductLoss saved = productLossRepositoryPort.save(loss);
            stockMovementRepositoryPort.save(StockMovement.loss(
                    StockMovement.ItemType.EXTRA, null, ext.id(), null,
                    BigDecimal.valueOf(units), BigDecimal.valueOf(prev), BigDecimal.valueOf(next),
                    uCost, totalCost, saved.getId(), loss.getReason(), userId));
            return saved;
        }
        return productLossRepositoryPort.save(loss);
    }

    private ProductLoss createSizeLoss(ProductLossCreateDTO req, ProductLoss loss, boolean shouldDeduct, Integer userId) {
        if (req.getSizeId() == null) {
            throw new BadRequestException("Debe especificar sizeId para registrar merma de masa.");
        }
        InventoryCatalogPort.SizeStock size = catalogPort.findSizeById(req.getSizeId())
                .orElseThrow(() -> new ResourceNotFoundException("Tama\u00f1o no encontrado"));
        int units = req.getQuantity().setScale(0, RoundingMode.HALF_UP).intValue();
        if (units <= 0) {
            throw new BadRequestException("La cantidad para masa debe ser al menos 1 unidad.");
        }

        loss.setSizeId(size.id());
        loss.setItemName("Masa " + size.name());
        loss.setUnit("und");
        loss.setQuantity(BigDecimal.valueOf(units));
        loss.setUnitCost(BigDecimal.ZERO);
        loss.setTotalLossCost(BigDecimal.ZERO);

        if (shouldDeduct) {
            int prev = size.stockQuantity();
            if (prev < units) {
                throw new BadRequestException(String.format(
                        "El stock actual de masa '%s' (%d und) es menor que la merma reportada (%d und).",
                        size.name(), prev, units));
            }
            int next = prev - units;
            catalogPort.updateSizeStock(size.id(), next, null);

            ProductLoss saved = productLossRepositoryPort.save(loss);
            stockMovementRepositoryPort.save(StockMovement.loss(
                    StockMovement.ItemType.SIZE, null, null, size.id(),
                    BigDecimal.valueOf(units), BigDecimal.valueOf(prev), BigDecimal.valueOf(next),
                    BigDecimal.ZERO, BigDecimal.ZERO, saved.getId(), loss.getReason(), userId));
            return saved;
        }
        return productLossRepositoryPort.save(loss);
    }

    private ProductLoss createPizzaLoss(ProductLossCreateDTO req, ProductLoss loss, boolean shouldDeduct, Integer userId) {
        if (req.getPizzaId() == null) {
            throw new BadRequestException("Debe especificar pizzaId para registrar merma de pizza.");
        }
        InventoryCatalogPort.PizzaSnapshot pizza = catalogPort.findPizzaById(req.getPizzaId())
                .orElseThrow(() -> new ResourceNotFoundException("Pizza no encontrada"));
        InventoryCatalogPort.SizeStock size = null;
        BigDecimal multiplier = BigDecimal.ONE;
        if (req.getSizeId() != null) {
            size = catalogPort.findSizeById(req.getSizeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Tama\u00f1o no encontrado"));
            if (size.recipeMultiplier() != null && size.recipeMultiplier().compareTo(BigDecimal.ZERO) > 0) {
                multiplier = size.recipeMultiplier();
            }
        }

        int units = req.getQuantity().setScale(0, RoundingMode.HALF_UP).intValue();
        if (units <= 0) {
            throw new BadRequestException("La cantidad de pizzas debe ser al menos 1 unidad.");
        }
        BigDecimal unitsDec = BigDecimal.valueOf(units);

        BigDecimal unitPizzaCost = BigDecimal.ZERO;
        Map<InventoryCatalogPort.IngredientStock, BigDecimal> toDeduct = new LinkedHashMap<>();

        for (InventoryCatalogPort.RecipeIngredientLine pi : catalogPort.findPizzaRecipe(pizza.id())) {
            if (pi.ingredientId() == null) continue;
            InventoryCatalogPort.IngredientStock ing = catalogPort.findIngredientById(pi.ingredientId()).orElse(null);
            if (ing == null) continue;
            BigDecimal perPizzaQty = (pi.quantity() != null ? pi.quantity() : new BigDecimal("50.00"))
                    .multiply(multiplier);
            BigDecimal uCost = ing.unitCost() != null ? ing.unitCost() : BigDecimal.ZERO;
            unitPizzaCost = unitPizzaCost.add(perPizzaQty.multiply(uCost));
            toDeduct.put(ing, perPizzaQty.multiply(unitsDec).setScale(2, RoundingMode.HALF_UP));
        }

        if (shouldDeduct) {
            for (Map.Entry<InventoryCatalogPort.IngredientStock, BigDecimal> entry : toDeduct.entrySet()) {
                InventoryCatalogPort.IngredientStock ing = entry.getKey();
                BigDecimal avail = ing.stockQuantity() != null ? ing.stockQuantity() : BigDecimal.ZERO;
                if (avail.compareTo(entry.getValue()) < 0) {
                    throw new BadRequestException(String.format(
                            "Stock insuficiente de '%s' para descontar la receta de la merma (disponible %.2f %s, requerido %.2f %s).",
                            ing.name(), avail, ing.unit(), entry.getValue(), ing.unit()));
                }
            }
        }

        BigDecimal roundedUnitCost = unitPizzaCost.setScale(4, RoundingMode.HALF_UP);
        BigDecimal totalCost = roundedUnitCost.multiply(unitsDec).setScale(2, RoundingMode.HALF_UP);
        String fullName = size != null ? pizza.name() + " (" + size.name() + ")" : pizza.name();

        loss.setPizzaId(pizza.id());
        loss.setSizeId(size != null ? size.id() : null);
        loss.setItemName(fullName);
        loss.setUnit("und");
        loss.setQuantity(unitsDec);
        loss.setUnitCost(roundedUnitCost);
        loss.setTotalLossCost(totalCost);
        ProductLoss saved = productLossRepositoryPort.save(loss);

        if (shouldDeduct) {
            for (Map.Entry<InventoryCatalogPort.IngredientStock, BigDecimal> entry : toDeduct.entrySet()) {
                InventoryCatalogPort.IngredientStock ing = entry.getKey();
                BigDecimal prev = ing.stockQuantity() != null ? ing.stockQuantity() : BigDecimal.ZERO;
                BigDecimal qty = entry.getValue();
                BigDecimal next = prev.subtract(qty).setScale(2, RoundingMode.HALF_UP);
                catalogPort.updateIngredientStock(ing.id(), next, null, null);

                BigDecimal uCost = ing.unitCost() != null ? ing.unitCost() : BigDecimal.ZERO;
                stockMovementRepositoryPort.save(StockMovement.loss(
                        StockMovement.ItemType.INGREDIENT, ing.id(), null, null,
                        qty, prev, next, uCost, qty.multiply(uCost).setScale(2, RoundingMode.HALF_UP),
                        saved.getId(), "Merma de pizza: " + fullName, userId));
            }

            if (size != null) {
                int prevSz = size.stockQuantity();
                int nextSz = Math.max(0, prevSz - units);
                catalogPort.updateSizeStock(size.id(), nextSz, null);

                stockMovementRepositoryPort.save(StockMovement.loss(
                        StockMovement.ItemType.SIZE, null, null, size.id(),
                        BigDecimal.valueOf(units), BigDecimal.valueOf(prevSz), BigDecimal.valueOf(nextSz),
                        BigDecimal.ZERO, BigDecimal.ZERO, saved.getId(), "Merma de masa para pizza: " + fullName, userId));
            }
        }

        return saved;
    }

    private boolean revertManualLossStock(ProductLoss loss, Integer userId) {
        if (loss.getItemType() == ProductLoss.ItemType.INGREDIENT && loss.getIngredientId() != null) {
            catalogPort.findIngredientById(loss.getIngredientId()).ifPresent(ing -> {
                BigDecimal prev = ing.stockQuantity() != null ? ing.stockQuantity() : BigDecimal.ZERO;
                BigDecimal add = loss.getQuantity() != null ? loss.getQuantity() : BigDecimal.ZERO;
                BigDecimal next = prev.add(add).setScale(2, RoundingMode.HALF_UP);
                catalogPort.updateIngredientStock(ing.id(), next, null, null);

                BigDecimal uCost = ing.unitCost() != null ? ing.unitCost() : BigDecimal.ZERO;
                stockMovementRepositoryPort.save(StockMovement.stockReturn(
                        StockMovement.ItemType.INGREDIENT, ing.id(), null, null,
                        add, prev, next, uCost, add.multiply(uCost).setScale(2, RoundingMode.HALF_UP),
                        "LOSS_REVERT", loss.getId(), "Reversi\u00f3n de registro de p\u00e9rdida #" + loss.getId(), userId));
            });
            return true;
        }
        if (loss.getItemType() == ProductLoss.ItemType.EXTRA && loss.getExtraId() != null) {
            catalogPort.findExtraById(loss.getExtraId()).ifPresent(ext -> {
                int prev = ext.stockQuantity();
                int add = loss.getQuantity() != null ? loss.getQuantity().setScale(0, RoundingMode.HALF_UP).intValue() : 0;
                int next = prev + add;
                catalogPort.updateExtraStock(ext.id(), next, null, null);

                BigDecimal uCost = ext.unitCost() != null ? ext.unitCost() : BigDecimal.ZERO;
                stockMovementRepositoryPort.save(StockMovement.stockReturn(
                        StockMovement.ItemType.EXTRA, null, ext.id(), null,
                        BigDecimal.valueOf(add), BigDecimal.valueOf(prev), BigDecimal.valueOf(next), uCost,
                        BigDecimal.valueOf(add).multiply(uCost).setScale(2, RoundingMode.HALF_UP),
                        "LOSS_REVERT", loss.getId(), "Reversi\u00f3n de registro de p\u00e9rdida #" + loss.getId(), userId));
            });
            return true;
        }
        if (loss.getItemType() == ProductLoss.ItemType.SIZE && loss.getSizeId() != null) {
            catalogPort.findSizeById(loss.getSizeId()).ifPresent(sz -> {
                int prev = sz.stockQuantity();
                int add = loss.getQuantity() != null ? loss.getQuantity().setScale(0, RoundingMode.HALF_UP).intValue() : 0;
                int next = prev + add;
                catalogPort.updateSizeStock(sz.id(), next, null);

                stockMovementRepositoryPort.save(StockMovement.stockReturn(
                        StockMovement.ItemType.SIZE, null, null, sz.id(),
                        BigDecimal.valueOf(add), BigDecimal.valueOf(prev), BigDecimal.valueOf(next),
                        BigDecimal.ZERO, BigDecimal.ZERO,
                        "LOSS_REVERT", loss.getId(), "Reversi\u00f3n de registro de p\u00e9rdida de masa #" + loss.getId(), userId));
            });
            return true;
        }
        return true;
    }
}
