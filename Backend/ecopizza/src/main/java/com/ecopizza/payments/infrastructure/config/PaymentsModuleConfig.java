package com.ecopizza.payments.infrastructure.config;

import com.ecopizza.payments.application.port.in.PaymentGatewayUseCase;
import com.ecopizza.payments.application.port.in.PaymentManagementUseCase;
import com.ecopizza.payments.application.port.in.PaymentMethodManagementUseCase;
import com.ecopizza.payments.application.port.out.PaymentCustomerPort;
import com.ecopizza.payments.application.port.out.PaymentGatewayClientPort;
import com.ecopizza.payments.application.usecase.gateway.ProcessMercadoPagoUseCase;
import com.ecopizza.payments.application.usecase.method.PaymentMethodManagementService;
import com.ecopizza.payments.application.usecase.payment.PaymentManagementService;
import com.ecopizza.payments.domain.port.out.PaymentMethodRepositoryPort;
import com.ecopizza.payments.domain.port.out.PaymentRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class PaymentsModuleConfig {

    @Bean
    public PaymentManagementUseCase paymentManagementUseCase(
            PaymentRepositoryPort paymentRepositoryPort,
            TransactionPort transactionPort) {
        return new PaymentManagementService(paymentRepositoryPort, transactionPort);
    }

    @Bean
    public PaymentMethodManagementUseCase paymentMethodManagementUseCase(
            PaymentMethodRepositoryPort paymentMethodRepositoryPort,
            PaymentRepositoryPort paymentRepositoryPort,
            TransactionPort transactionPort,
            CachePort cachePort) {
        return new PaymentMethodManagementService(
                paymentMethodRepositoryPort, paymentRepositoryPort, transactionPort, cachePort);
    }

    @Bean
    public PaymentGatewayUseCase paymentGatewayUseCase(
            PaymentCustomerPort paymentCustomerPort,
            PaymentMethodManagementUseCase paymentMethodManagementUseCase,
            PaymentGatewayClientPort paymentGatewayClientPort) {
        return new ProcessMercadoPagoUseCase(
                paymentCustomerPort, paymentMethodManagementUseCase, paymentGatewayClientPort);
    }
}
