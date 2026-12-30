package com.ecopizza.shared.settings.infrastructure.in.web;

import com.ecopizza.shared.settings.application.dto.DeliveryFeeConfigDTO;
import com.ecopizza.shared.settings.application.dto.UpdateDeliveryFeeRequestDTO;
import com.ecopizza.shared.settings.application.port.in.StoreSettingsUseCase;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;

@RestController
@RequestMapping("/api/settings/delivery-fee")
public class StoreSettingsController {

    private final StoreSettingsUseCase storeSettingsUseCase;

    public StoreSettingsController(StoreSettingsUseCase storeSettingsUseCase) {
        this.storeSettingsUseCase = storeSettingsUseCase;
    }

    @GetMapping
    public ResponseEntity<DeliveryFeeConfigDTO> getDeliveryFee() {
        return ResponseEntity.ok(storeSettingsUseCase.getDeliveryFeeConfig());
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DeliveryFeeConfigDTO> updateDeliveryFee(@RequestBody UpdateDeliveryFeeRequestDTO request) {
        BigDecimal fee = request != null ? request.deliveryFee() : null;
        DeliveryFeeConfigDTO cfg = storeSettingsUseCase.updateDeliveryFee(fee);
        return ResponseEntity.ok(cfg.withMessage("Costo de delivery actualizado correctamente"));
    }
}
