package com.ecopizza.finance.application.port.in;

import com.ecopizza.finance.application.dto.ProfitLossDashboardDTO;

import java.time.LocalDate;

public interface FinancialDashboardUseCase {

    ProfitLossDashboardDTO getProfitLossReport(
            LocalDate startDate,
            LocalDate endDate,
            String groupBy,
            boolean onlyDelivered
    );
}
