package com.ecopizza.shared.settings.infrastructure.config;

import com.ecopizza.shared.settings.application.port.in.StoreSettingsUseCase;
import com.ecopizza.shared.settings.application.port.out.StoreSettingsRepositoryPort;
import com.ecopizza.shared.settings.application.usecase.ManageStoreSettingsUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SharedSettingsModuleConfig {

    @Bean
    public StoreSettingsUseCase storeSettingsUseCase(StoreSettingsRepositoryPort settingsRepository) {
        return new ManageStoreSettingsUseCase(settingsRepository);
    }
}
