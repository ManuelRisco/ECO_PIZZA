package com.ecopizza.finance.infrastructure.in.web;

import com.ecopizza.finance.application.dto.ProfitLossDashboardDTO;
import com.ecopizza.finance.application.port.in.FinancialDashboardUseCase;
import com.ecopizza.shared.api.ApiResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/analytics")
@PreAuthorize("hasRole('ADMIN')")
public class FinancialDashboardController {

    private final FinancialDashboardUseCase financialDashboardUseCase;

    public FinancialDashboardController(FinancialDashboardUseCase financialDashboardUseCase) {
        this.financialDashboardUseCase = financialDashboardUseCase;
    }

    @GetMapping("/profit-loss")
    public ResponseEntity<ApiResponse<ProfitLossDashboardDTO>> getProfitLoss(
            @RequestParam(value = "startDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(value = "groupBy", defaultValue = "DAY") String groupBy,
            @RequestParam(value = "onlyDelivered", defaultValue = "false") boolean onlyDelivered) {
        return ResponseEntity.ok(ApiResponse.success(
                financialDashboardUseCase.getProfitLossReport(startDate, endDate, groupBy, onlyDelivered)));
    }
}
