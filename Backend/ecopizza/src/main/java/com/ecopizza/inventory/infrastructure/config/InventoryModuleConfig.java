package com.ecopizza.inventory.infrastructure.config;

import com.ecopizza.billing.application.port.in.ElectronicBillingUseCase;
import com.ecopizza.inventory.application.port.in.InventoryAdjustmentUseCase;
import com.ecopizza.inventory.application.port.in.OrderStockUseCase;
import com.ecopizza.inventory.application.port.in.ProductLossCommandUseCase;
import com.ecopizza.inventory.application.port.out.InventoryCatalogPort;
import com.ecopizza.inventory.application.port.out.InventoryOrderPort;
import com.ecopizza.inventory.application.port.out.InventoryUserLookupPort;
import com.ecopizza.inventory.application.usecase.loss.ManageDirectLossHandler;
import com.ecopizza.inventory.application.usecase.loss.ManageOrderLossHandler;
import com.ecopizza.inventory.application.usecase.loss.ProductLossCoordinator;
import com.ecopizza.inventory.application.usecase.loss.QueryProductLossUseCaseImpl;
import com.ecopizza.inventory.application.usecase.stock.AdjustInventoryStockUseCaseImpl;
import com.ecopizza.inventory.application.usecase.stock.CatalogCacheEvictionSupport;
import com.ecopizza.inventory.application.usecase.stock.DeductOrderStockHandler;
import com.ecopizza.inventory.application.usecase.stock.OrderStockCoordinator;
import com.ecopizza.inventory.application.usecase.stock.QueryInventoryUseCaseImpl;
import com.ecopizza.inventory.application.usecase.stock.RestoreOrderStockHandler;
import com.ecopizza.inventory.domain.port.out.ProductLossRepositoryPort;
import com.ecopizza.inventory.domain.port.out.StockMovementRepositoryPort;
import com.ecopizza.notifications.application.port.in.OrderNotificationUseCase;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.DomainEventPublisherPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class InventoryModuleConfig {

    @Bean
    public CatalogCacheEvictionSupport catalogCacheEvictionSupport(
            @Autowired(required = false) CachePort cachePort,
            @Autowired(required = false) DomainEventPublisherPort domainEventPublisherPort) {
        return new CatalogCacheEvictionSupport(cachePort, domainEventPublisherPort);
    }

    @Bean
    public QueryInventoryUseCaseImpl queryInventoryUseCaseImpl(
            InventoryCatalogPort catalogPort,
            StockMovementRepositoryPort stockMovementRepositoryPort,
            InventoryUserLookupPort userLookupPort,
            TransactionPort transactionPort) {
        return new QueryInventoryUseCaseImpl(
                catalogPort, stockMovementRepositoryPort, userLookupPort, transactionPort);
    }

    @Bean
    public InventoryAdjustmentUseCase inventoryAdjustmentUseCase(
            InventoryCatalogPort catalogPort,
            StockMovementRepositoryPort stockMovementRepositoryPort,
            QueryInventoryUseCaseImpl queryInventoryUseCase,
            CatalogCacheEvictionSupport cacheEvictionSupport,
            TransactionPort transactionPort) {
        return new AdjustInventoryStockUseCaseImpl(
                catalogPort, stockMovementRepositoryPort, queryInventoryUseCase, cacheEvictionSupport, transactionPort);
    }

    @Bean
    public DeductOrderStockHandler deductOrderStockHandler(
            InventoryCatalogPort catalogPort,
            StockMovementRepositoryPort stockMovementRepositoryPort,
            CatalogCacheEvictionSupport cacheEvictionSupport,
            TransactionPort transactionPort) {
        return new DeductOrderStockHandler(
                catalogPort, stockMovementRepositoryPort, cacheEvictionSupport, transactionPort);
    }

    @Bean
    public RestoreOrderStockHandler restoreOrderStockHandler(
            InventoryCatalogPort catalogPort,
            InventoryOrderPort orderPort,
            StockMovementRepositoryPort stockMovementRepositoryPort,
            CatalogCacheEvictionSupport cacheEvictionSupport,
            TransactionPort transactionPort) {
        return new RestoreOrderStockHandler(
                catalogPort, orderPort, stockMovementRepositoryPort, cacheEvictionSupport, transactionPort);
    }

    @Bean
    public OrderStockUseCase orderStockUseCase(
            DeductOrderStockHandler deductOrderStockHandler,
            RestoreOrderStockHandler restoreOrderStockHandler,
            CatalogCacheEvictionSupport cacheEvictionSupport) {
        return new OrderStockCoordinator(deductOrderStockHandler, restoreOrderStockHandler, cacheEvictionSupport);
    }

    @Bean
    public QueryProductLossUseCaseImpl queryProductLossUseCaseImpl(
            ProductLossRepositoryPort productLossRepositoryPort,
            InventoryCatalogPort catalogPort,
            InventoryOrderPort orderPort,
            InventoryUserLookupPort userLookupPort,
            TransactionPort transactionPort) {
        return new QueryProductLossUseCaseImpl(
                productLossRepositoryPort, catalogPort, orderPort, userLookupPort, transactionPort);
    }

    @Bean
    public ManageDirectLossHandler manageDirectLossHandler(
            ProductLossRepositoryPort productLossRepositoryPort,
            InventoryCatalogPort catalogPort,
            StockMovementRepositoryPort stockMovementRepositoryPort,
            OrderStockUseCase orderStockUseCase,
            QueryProductLossUseCaseImpl queryProductLossUseCase,
            TransactionPort transactionPort) {
        return new ManageDirectLossHandler(
                productLossRepositoryPort, catalogPort, stockMovementRepositoryPort,
                orderStockUseCase, queryProductLossUseCase, transactionPort);
    }

    @Bean
    public ManageOrderLossHandler manageOrderLossHandler(
            ProductLossRepositoryPort productLossRepositoryPort,
            InventoryCatalogPort catalogPort,
            InventoryOrderPort orderPort,
            StockMovementRepositoryPort stockMovementRepositoryPort,
            OrderStockUseCase orderStockUseCase,
            QueryProductLossUseCaseImpl queryProductLossUseCase,
            TransactionPort transactionPort,
            @Autowired(required = false) ElectronicBillingUseCase electronicBillingUseCase,
            @Autowired(required = false) OrderNotificationUseCase orderNotificationUseCase) {
        return new ManageOrderLossHandler(
                productLossRepositoryPort, catalogPort, orderPort, stockMovementRepositoryPort,
                orderStockUseCase, queryProductLossUseCase, transactionPort,
                electronicBillingUseCase, orderNotificationUseCase);
    }

    @Bean
    public ProductLossCommandUseCase productLossCommandUseCase(
            ManageDirectLossHandler directLossHandler,
            ManageOrderLossHandler orderLossHandler) {
        return new ProductLossCoordinator(directLossHandler, orderLossHandler);
    }
}
