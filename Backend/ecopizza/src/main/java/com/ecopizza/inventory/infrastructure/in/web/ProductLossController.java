package com.ecopizza.inventory.infrastructure.in.web;

import com.ecopizza.shared.api.ApiResponse;
import com.ecopizza.inventory.application.dto.OrderLossCandidateDTO;
import com.ecopizza.inventory.application.dto.OrderLossCreateDTO;
import com.ecopizza.inventory.application.dto.ProductLossCreateDTO;
import com.ecopizza.inventory.application.dto.ProductLossDTO;
import com.ecopizza.shared.security.SecurityUtils;
import com.ecopizza.inventory.application.port.in.ProductLossCommandUseCase;
import com.ecopizza.inventory.application.port.in.ProductLossQueryUseCase;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/losses")
@PreAuthorize("hasRole('ADMIN')")
public class ProductLossController {

    private final ProductLossQueryUseCase productLossQueryUseCase;
    private final ProductLossCommandUseCase productLossCommandUseCase;
    private final SecurityUtils securityUtils;

    public ProductLossController(ProductLossQueryUseCase productLossQueryUseCase,
                                 ProductLossCommandUseCase productLossCommandUseCase,
                                 SecurityUtils securityUtils) {
        this.productLossQueryUseCase = productLossQueryUseCase;
        this.productLossCommandUseCase = productLossCommandUseCase;
        this.securityUtils = securityUtils;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ProductLossDTO>>> listLosses(
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "itemType", required = false) String itemType) {
        return ResponseEntity.ok(ApiResponse.success(
                productLossQueryUseCase.listLosses(startDate, endDate, category, itemType)));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getSummary(
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ResponseEntity.ok(ApiResponse.success(
                productLossQueryUseCase.getLossesSummary(startDate, endDate)));
    }

    @GetMapping("/pullable-orders")
    public ResponseEntity<ApiResponse<List<OrderLossCandidateDTO>>> listPullableOrders() {
        return ResponseEntity.ok(ApiResponse.success(productLossQueryUseCase.listPullableOrders()));
    }

    @PostMapping("/from-order")
    public ResponseEntity<ApiResponse<List<ProductLossDTO>>> createLossesFromOrder(
            @RequestBody OrderLossCreateDTO req) {
        Integer userId = securityUtils.getCurrentUserId();
        List<ProductLossDTO> created = productLossCommandUseCase.createLossesFromOrder(req, userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created,
                        "Pedido #" + req.getOrderId() + " anulado y " + created.size() + " producto(s) registrado(s) como pérdida"));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<ProductLossDTO>> createLoss(@RequestBody ProductLossCreateDTO req) {
        Integer userId = securityUtils.getCurrentUserId();
        ProductLossDTO created = productLossCommandUseCase.createLoss(req, userId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(created, "Pérdida de producto registrada correctamente"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ProductLossDTO>> updateLoss(
            @PathVariable("id") Integer id,
            @RequestBody ProductLossCreateDTO req) {
        ProductLossDTO updated = productLossCommandUseCase.updateLoss(id, req);
        return ResponseEntity.ok(ApiResponse.success(updated, "Pérdida actualizada correctamente"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteLoss(
            @PathVariable("id") Integer id,
            @RequestParam(value = "restoreStock", defaultValue = "true") boolean restoreStock) {
        Integer userId = securityUtils.getCurrentUserId();
        productLossCommandUseCase.deleteLoss(id, restoreStock, userId);
        return ResponseEntity.ok(ApiResponse.success(null, "Registro de pérdida eliminado correctamente"));
    }
}

