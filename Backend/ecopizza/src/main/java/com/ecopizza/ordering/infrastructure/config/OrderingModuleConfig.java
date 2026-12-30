package com.ecopizza.ordering.infrastructure.config;

import com.ecopizza.billing.application.port.in.ElectronicBillingUseCase;
import com.ecopizza.inventory.application.port.in.OrderStockUseCase;
import com.ecopizza.inventory.application.port.in.ProductLossCommandUseCase;
import com.ecopizza.notifications.application.port.in.OrderNotificationUseCase;
import com.ecopizza.notifications.application.port.in.StockAlertNotificationUseCase;
import com.ecopizza.ordering.application.port.in.CheckoutOrderUseCase;
import com.ecopizza.ordering.application.port.in.OrderItemExtraManagementUseCase;
import com.ecopizza.ordering.application.port.in.OrderItemManagementUseCase;
import com.ecopizza.ordering.application.port.in.OrderManagementUseCase;
import com.ecopizza.ordering.application.port.in.OrderQueryUseCase;
import com.ecopizza.ordering.application.port.in.OrderTrackingManagementUseCase;
import com.ecopizza.ordering.application.port.in.ReviewManagementUseCase;
import com.ecopizza.ordering.application.port.out.OrderReadPort;
import com.ecopizza.ordering.application.port.out.OrderingAddressPort;
import com.ecopizza.ordering.application.port.out.OrderingCatalogPricingPort;
import com.ecopizza.ordering.application.port.out.OrderingDeliveryFeePort;
import com.ecopizza.ordering.application.port.out.OrderingPaymentPort;
import com.ecopizza.ordering.application.port.out.OrderingPromotionPort;
import com.ecopizza.ordering.application.usecase.checkout.CheckoutOrderService;
import com.ecopizza.ordering.application.usecase.item.OrderItemExtraManagementService;
import com.ecopizza.ordering.application.usecase.item.OrderItemManagementService;
import com.ecopizza.ordering.application.usecase.lifecycle.OrderLifecycleCoordinator;
import com.ecopizza.ordering.application.usecase.lifecycle.OrderStatusTransitionHandler;
import com.ecopizza.ordering.application.usecase.order.OrderManagementService;
import com.ecopizza.ordering.application.usecase.query.OrderQueryUseCaseImpl;
import com.ecopizza.ordering.application.usecase.review.ReviewManagementService;
import com.ecopizza.ordering.application.usecase.tracking.OrderTrackingManagementService;
import com.ecopizza.ordering.domain.port.out.OrderItemExtraRepositoryPort;
import com.ecopizza.ordering.domain.port.out.OrderItemRepositoryPort;
import com.ecopizza.ordering.domain.port.out.OrderRepositoryPort;
import com.ecopizza.ordering.domain.port.out.OrderTrackingRepositoryPort;
import com.ecopizza.ordering.domain.port.out.ReviewRepositoryPort;
import com.ecopizza.payments.application.port.in.PaymentGatewayUseCase;
import com.ecopizza.shared.domain.port.out.DomainEventPublisherPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OrderingModuleConfig {

    @Bean
    public OrderManagementUseCase orderManagementUseCase(
            OrderRepositoryPort orderRepositoryPort,
            TransactionPort transactionPort) {
        return new OrderManagementService(orderRepositoryPort, transactionPort);
    }

    @Bean
    public OrderItemManagementUseCase orderItemManagementUseCase(
            OrderItemRepositoryPort orderItemRepositoryPort,
            OrderingCatalogPricingPort catalogPricingPort,
            TransactionPort transactionPort) {
        return new OrderItemManagementService(orderItemRepositoryPort, catalogPricingPort, transactionPort);
    }

    @Bean
    public OrderItemExtraManagementUseCase orderItemExtraManagementUseCase(
            OrderItemExtraRepositoryPort extraRepositoryPort,
            TransactionPort transactionPort) {
        return new OrderItemExtraManagementService(extraRepositoryPort, transactionPort);
    }

    @Bean
    public OrderTrackingManagementUseCase orderTrackingManagementUseCase(
            OrderTrackingRepositoryPort trackingRepositoryPort,
            TransactionPort transactionPort) {
        return new OrderTrackingManagementService(trackingRepositoryPort, transactionPort);
    }

    @Bean
    public ReviewManagementUseCase reviewManagementUseCase(
            ReviewRepositoryPort reviewRepositoryPort,
            TransactionPort transactionPort) {
        return new ReviewManagementService(reviewRepositoryPort, transactionPort);
    }

    @Bean
    public OrderQueryUseCase orderQueryUseCase(
            OrderReadPort orderReadPort,
            TransactionPort transactionPort) {
        return new OrderQueryUseCaseImpl(orderReadPort, transactionPort);
    }

    @Bean
    public CheckoutOrderUseCase checkoutOrderUseCase(
            OrderManagementUseCase orderManagementUseCase,
            OrderItemManagementUseCase orderItemManagementUseCase,
            OrderItemExtraManagementUseCase orderItemExtraManagementUseCase,
            OrderingAddressPort addressPort,
            OrderingCatalogPricingPort catalogPricingPort,
            OrderingPaymentPort paymentPort,
            @Autowired(required = false) OrderingPromotionPort promotionPort,
            @Autowired(required = false) OrderingDeliveryFeePort deliveryFeePort,
            @Autowired(required = false) OrderStockUseCase orderStockUseCase,
            @Autowired(required = false) ElectronicBillingUseCase electronicBillingUseCase,
            @Autowired(required = false) PaymentGatewayUseCase paymentGatewayUseCase,
            @Autowired(required = false) DomainEventPublisherPort domainEventPublisherPort,
            TransactionPort transactionPort) {
        return new CheckoutOrderService(
                orderManagementUseCase,
                orderItemManagementUseCase,
                orderItemExtraManagementUseCase,
                addressPort,
                catalogPricingPort,
                paymentPort,
                promotionPort,
                deliveryFeePort,
                orderStockUseCase,
                electronicBillingUseCase,
                paymentGatewayUseCase,
                domainEventPublisherPort,
                transactionPort);
    }

    @Bean
    public OrderStatusTransitionHandler orderStatusTransitionHandler(
            OrderManagementUseCase orderManagementUseCase,
            @Autowired(required = false) OrderingPaymentPort orderingPaymentPort,
            OrderStockUseCase orderStockUseCase,
            ProductLossCommandUseCase productLossCommandUseCase,
            TransactionPort transactionPort) {
        return new OrderStatusTransitionHandler(
                orderManagementUseCase,
                orderingPaymentPort,
                orderStockUseCase,
                productLossCommandUseCase,
                transactionPort);
    }

    @Bean
    public OrderLifecycleCoordinator orderLifecycleCoordinator(
            OrderManagementUseCase orderManagementUseCase,
            CheckoutOrderUseCase checkoutOrderUseCase,
            OrderStatusTransitionHandler statusTransitionHandler,
            @Autowired(required = false) OrderingPromotionPort promotionPort,
            @Autowired(required = false) OrderingDeliveryFeePort deliveryFeePort,
            @Autowired(required = false) OrderNotificationUseCase orderNotificationUseCase,
            @Autowired(required = false) StockAlertNotificationUseCase stockAlertNotificationUseCase,
            @Autowired(required = false) ElectronicBillingUseCase electronicBillingUseCase,
            TransactionPort transactionPort) {
        return new OrderLifecycleCoordinator(
                orderManagementUseCase,
                checkoutOrderUseCase,
                statusTransitionHandler,
                promotionPort,
                deliveryFeePort,
                orderNotificationUseCase,
                stockAlertNotificationUseCase,
                electronicBillingUseCase,
                transactionPort);
    }
}
