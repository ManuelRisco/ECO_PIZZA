package com.ecopizza.finance.infrastructure.config;

import com.ecopizza.finance.application.port.in.FinancialDashboardUseCase;
import com.ecopizza.finance.application.port.in.ProductionCostUseCase;
import com.ecopizza.finance.application.port.out.FinancialMetricsReadPort;
import com.ecopizza.finance.application.port.out.ProductionCatalogReadPort;
import com.ecopizza.finance.application.usecase.costing.CalculateCatalogCostsHandler;
import com.ecopizza.finance.application.usecase.costing.EstimateProductionBatchHandler;
import com.ecopizza.finance.application.usecase.costing.ProductionCostCoordinator;
import com.ecopizza.finance.application.usecase.dashboard.GetProfitLossDashboardHandler;
import com.ecopizza.finance.application.usecase.dashboard.ProfitLossSeriesAggregator;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class FinanceModuleConfig {

    @Bean
    public FinancialDashboardUseCase financialDashboardUseCase(FinancialMetricsReadPort metricsReadPort,
                                                               TransactionPort transactionPort) {
        return new GetProfitLossDashboardHandler(metricsReadPort, new ProfitLossSeriesAggregator(), transactionPort);
    }

    @Bean
    public ProductionCostUseCase productionCostUseCase(ProductionCatalogReadPort catalogReadPort,
                                                       TransactionPort transactionPort) {
        CalculateCatalogCostsHandler catalogCostsHandler = new CalculateCatalogCostsHandler(catalogReadPort);
        EstimateProductionBatchHandler batchHandler = new EstimateProductionBatchHandler(catalogReadPort);
        return new ProductionCostCoordinator(catalogCostsHandler, batchHandler, transactionPort);
    }
}
