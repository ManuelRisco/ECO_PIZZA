package com.ecopizza.identity.infrastructure.config;

import com.ecopizza.identity.application.mapper.UsuarioMapper;
import com.ecopizza.identity.application.port.in.AddressManagementUseCase;
import com.ecopizza.identity.application.port.in.AuditLogUseCase;
import com.ecopizza.identity.application.port.in.AuthRecoveryAndGoogleUseCase;
import com.ecopizza.identity.application.port.in.SessionLogUseCase;
import com.ecopizza.identity.application.port.in.UsuarioManagementUseCase;
import com.ecopizza.identity.application.port.out.GoogleIdentityProviderPort;
import com.ecopizza.identity.application.port.out.PasswordResetOtpStorePort;
import com.ecopizza.identity.application.usecase.AuthRecoveryAndGoogleCoordinator;
import com.ecopizza.identity.application.usecase.address.AddressManagementService;
import com.ecopizza.identity.application.usecase.audit.AuditLogServiceImpl;
import com.ecopizza.identity.application.usecase.google.GoogleAuthHandler;
import com.ecopizza.identity.application.usecase.recovery.PasswordRecoveryHandler;
import com.ecopizza.identity.application.usecase.session.SessionLogServiceImpl;
import com.ecopizza.identity.application.usecase.user.RegisterUsuarioHandler;
import com.ecopizza.identity.application.usecase.user.UpdateUsuarioHandler;
import com.ecopizza.identity.application.usecase.user.UsuarioManagementCoordinator;
import com.ecopizza.identity.application.usecase.user.UsuarioSessionHandler;
import com.ecopizza.identity.domain.port.out.AddressRepositoryPort;
import com.ecopizza.identity.domain.port.out.AuditLogRepositoryPort;
import com.ecopizza.identity.domain.port.out.SessionLogRepositoryPort;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.notifications.application.port.in.OrderNotificationUseCase;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.PasswordHasherPort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IdentityModuleConfig {

    @Bean
    public UsuarioMapper usuarioMapper() {
        return new UsuarioMapper();
    }

    @Bean
    public UsuarioManagementUseCase usuarioManagementUseCase(
            UsuarioRepositoryPort usuarioRepositoryPort,
            PasswordHasherPort passwordHasher,
            TransactionPort transactionPort,
            CachePort cachePort) {
        RegisterUsuarioHandler registerHandler = new RegisterUsuarioHandler(
                usuarioRepositoryPort, passwordHasher, transactionPort);
        UpdateUsuarioHandler updateHandler = new UpdateUsuarioHandler(
                usuarioRepositoryPort, passwordHasher, transactionPort, cachePort);
        UsuarioSessionHandler sessionHandler = new UsuarioSessionHandler(
                usuarioRepositoryPort, passwordHasher, transactionPort, cachePort);
        return new UsuarioManagementCoordinator(registerHandler, updateHandler, sessionHandler);
    }

    @Bean
    public AuthRecoveryAndGoogleUseCase authRecoveryAndGoogleUseCase(
            UsuarioRepositoryPort usuarioRepositoryPort,
            OrderNotificationUseCase orderNotificationUseCase,
            GoogleIdentityProviderPort googleIdentityProvider,
            PasswordResetOtpStorePort otpStorePort,
            PasswordHasherPort passwordHasher,
            TransactionPort transactionPort,
            CachePort cachePort) {
        PasswordRecoveryHandler recoveryHandler = new PasswordRecoveryHandler(
                usuarioRepositoryPort, orderNotificationUseCase, otpStorePort, passwordHasher, transactionPort, cachePort);
        GoogleAuthHandler googleHandler = new GoogleAuthHandler(
                usuarioRepositoryPort, googleIdentityProvider, passwordHasher, transactionPort, cachePort);
        return new AuthRecoveryAndGoogleCoordinator(recoveryHandler, googleHandler);
    }

    @Bean
    public AddressManagementUseCase addressManagementUseCase(
            AddressRepositoryPort addressRepositoryPort,
            TransactionPort transactionPort) {
        return new AddressManagementService(addressRepositoryPort, transactionPort);
    }

    @Bean
    public AuditLogUseCase auditLogUseCase(
            AuditLogRepositoryPort auditLogRepositoryPort,
            UsuarioRepositoryPort usuarioRepositoryPort,
            TransactionPort transactionPort) {
        return new AuditLogServiceImpl(auditLogRepositoryPort, usuarioRepositoryPort, transactionPort);
    }

    @Bean
    public SessionLogUseCase sessionLogUseCase(
            SessionLogRepositoryPort sessionLogRepositoryPort,
            UsuarioRepositoryPort usuarioRepositoryPort,
            TransactionPort transactionPort) {
        return new SessionLogServiceImpl(sessionLogRepositoryPort, usuarioRepositoryPort, transactionPort);
    }
}
