package com.ecopizza.finance.application.usecase.costing;

import com.ecopizza.finance.application.dto.ProductionCatalogCostDTO;
import com.ecopizza.finance.application.dto.ProductionEstimateRequestDTO;
import com.ecopizza.finance.application.dto.ProductionEstimateResponseDTO;
import com.ecopizza.finance.application.port.in.ProductionCostUseCase;
import com.ecopizza.shared.domain.port.out.TransactionPort;

public class ProductionCostCoordinator implements ProductionCostUseCase {

    private final CalculateCatalogCostsHandler calculateCatalogCostsHandler;
    private final EstimateProductionBatchHandler estimateProductionBatchHandler;
    private final TransactionPort transactionPort;

    public ProductionCostCoordinator(CalculateCatalogCostsHandler calculateCatalogCostsHandler,
                                     EstimateProductionBatchHandler estimateProductionBatchHandler,
                                     TransactionPort transactionPort) {
        this.calculateCatalogCostsHandler = calculateCatalogCostsHandler;
        this.estimateProductionBatchHandler = estimateProductionBatchHandler;
        this.transactionPort = transactionPort;
    }

    @Override
    public ProductionCatalogCostDTO getCatalogCosts() {
        return transactionPort.executeReadOnly(calculateCatalogCostsHandler::getCatalogCosts);
    }

    @Override
    public ProductionEstimateResponseDTO estimateBatch(ProductionEstimateRequestDTO req) {
        return transactionPort.executeReadOnly(() -> estimateProductionBatchHandler.estimateBatch(req));
    }
}
