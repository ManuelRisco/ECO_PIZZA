package com.ecopizza.finance.infrastructure.in.web;

import com.ecopizza.finance.application.dto.ProductionCatalogCostDTO;
import com.ecopizza.finance.application.dto.ProductionEstimateRequestDTO;
import com.ecopizza.finance.application.dto.ProductionEstimateResponseDTO;
import com.ecopizza.finance.application.port.in.ProductionCostUseCase;
import com.ecopizza.shared.api.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/production")
@PreAuthorize("hasRole('ADMIN')")
public class ProductionCostController {

    private final ProductionCostUseCase productionCostUseCase;

    public ProductionCostController(ProductionCostUseCase productionCostUseCase) {
        this.productionCostUseCase = productionCostUseCase;
    }

    @GetMapping("/catalog-costs")
    public ResponseEntity<ApiResponse<ProductionCatalogCostDTO>> getCatalogCosts() {
        return ResponseEntity.ok(ApiResponse.success(productionCostUseCase.getCatalogCosts()));
    }

    @PostMapping("/estimate")
    public ResponseEntity<ApiResponse<ProductionEstimateResponseDTO>> estimateBatch(
            @RequestBody ProductionEstimateRequestDTO req) {
        return ResponseEntity.ok(ApiResponse.success(productionCostUseCase.estimateBatch(req)));
    }
}
