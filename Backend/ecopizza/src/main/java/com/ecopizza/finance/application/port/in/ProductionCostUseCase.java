package com.ecopizza.finance.application.port.in;

import com.ecopizza.finance.application.dto.ProductionCatalogCostDTO;
import com.ecopizza.finance.application.dto.ProductionEstimateRequestDTO;
import com.ecopizza.finance.application.dto.ProductionEstimateResponseDTO;

public interface ProductionCostUseCase {

    ProductionCatalogCostDTO getCatalogCosts();

    ProductionEstimateResponseDTO estimateBatch(ProductionEstimateRequestDTO req);
}
