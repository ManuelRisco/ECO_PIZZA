package com.ecopizza.catalog.infrastructure.config;

import com.ecopizza.catalog.application.mapper.CategoryMapper;
import com.ecopizza.catalog.application.mapper.PizzaMapper;
import com.ecopizza.catalog.application.port.in.CategoryManagementUseCase;
import com.ecopizza.catalog.application.port.in.ExtraManagementUseCase;
import com.ecopizza.catalog.application.port.in.FavoriteManagementUseCase;
import com.ecopizza.catalog.application.port.in.FileUploadUseCase;
import com.ecopizza.catalog.application.port.in.IngredientManagementUseCase;
import com.ecopizza.catalog.application.port.in.PizzaCatalogUseCase;
import com.ecopizza.catalog.application.port.in.PizzaIngredientManagementUseCase;
import com.ecopizza.catalog.application.port.in.PizzaManagementUseCase;
import com.ecopizza.catalog.application.port.in.PromotionManagementUseCase;
import com.ecopizza.catalog.application.port.in.SizeManagementUseCase;
import com.ecopizza.catalog.application.port.out.FileStoragePort;
import com.ecopizza.catalog.application.port.out.PromotionCustomerHistoryPort;
import com.ecopizza.catalog.application.usecase.category.CategoryManagementService;
import com.ecopizza.catalog.application.usecase.extra.ExtraManagementService;
import com.ecopizza.catalog.application.usecase.favorite.FavoriteManagementService;
import com.ecopizza.catalog.application.usecase.ingredient.IngredientManagementService;
import com.ecopizza.catalog.application.usecase.pizza.PizzaCatalogCommandHandler;
import com.ecopizza.catalog.application.usecase.pizza.PizzaCatalogCoordinator;
import com.ecopizza.catalog.application.usecase.pizza.PizzaCatalogQueryHandler;
import com.ecopizza.catalog.application.usecase.pizza.PizzaManagementService;
import com.ecopizza.catalog.application.usecase.pizza.PizzaRecipeEnricher;
import com.ecopizza.catalog.application.usecase.promotion.PromotionCoordinator;
import com.ecopizza.catalog.application.usecase.promotion.PromotionCrudHandler;
import com.ecopizza.catalog.application.usecase.promotion.PromotionUsageHandler;
import com.ecopizza.catalog.application.usecase.promotion.PromotionValidationHandler;
import com.ecopizza.catalog.application.usecase.recipe.PizzaIngredientManagementService;
import com.ecopizza.catalog.application.usecase.size.SizeManagementService;
import com.ecopizza.catalog.application.usecase.upload.FileUploadServiceImpl;
import com.ecopizza.catalog.domain.port.out.CategoryRepositoryPort;
import com.ecopizza.catalog.domain.port.out.ExtraRepositoryPort;
import com.ecopizza.catalog.domain.port.out.FavoriteRepositoryPort;
import com.ecopizza.catalog.domain.port.out.IngredientRepositoryPort;
import com.ecopizza.catalog.domain.port.out.PizzaIngredientRepositoryPort;
import com.ecopizza.catalog.domain.port.out.PizzaRepositoryPort;
import com.ecopizza.catalog.domain.port.out.PromotionRepositoryPort;
import com.ecopizza.catalog.domain.port.out.SizeRepositoryPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CatalogModuleConfig {

    @Bean
    public CategoryMapper categoryMapper() {
        return new CategoryMapper();
    }

    @Bean
    public PizzaMapper pizzaMapper() {
        return new PizzaMapper();
    }

    @Bean
    public CategoryManagementUseCase categoryManagementUseCase(CategoryRepositoryPort categoryRepository,
                                                               PizzaRepositoryPort pizzaRepository,
                                                               TransactionPort transactionPort,
                                                               CachePort cachePort) {
        return new CategoryManagementService(categoryRepository, pizzaRepository, transactionPort, cachePort);
    }

    @Bean
    public ExtraManagementUseCase extraManagementUseCase(ExtraRepositoryPort extraRepository,
                                                         TransactionPort transactionPort,
                                                         CachePort cachePort) {
        return new ExtraManagementService(extraRepository, transactionPort, cachePort);
    }

    @Bean
    public FavoriteManagementUseCase favoriteManagementUseCase(FavoriteRepositoryPort favoriteRepository,
                                                               TransactionPort transactionPort) {
        return new FavoriteManagementService(favoriteRepository, transactionPort);
    }

    @Bean
    public FileUploadUseCase fileUploadUseCase(FileStoragePort fileStoragePort) {
        return new FileUploadServiceImpl(fileStoragePort);
    }

    @Bean
    public IngredientManagementUseCase ingredientManagementUseCase(IngredientRepositoryPort ingredientRepository,
                                                                   TransactionPort transactionPort,
                                                                   CachePort cachePort) {
        return new IngredientManagementService(ingredientRepository, transactionPort, cachePort);
    }

    @Bean
    public SizeManagementUseCase sizeManagementUseCase(SizeRepositoryPort sizeRepository,
                                                       TransactionPort transactionPort,
                                                       CachePort cachePort) {
        return new SizeManagementService(sizeRepository, transactionPort, cachePort);
    }

    @Bean
    public PizzaIngredientManagementUseCase pizzaIngredientManagementUseCase(
            PizzaIngredientRepositoryPort pizzaIngredientRepository,
            TransactionPort transactionPort,
            CachePort cachePort) {
        return new PizzaIngredientManagementService(pizzaIngredientRepository, transactionPort, cachePort);
    }

    @Bean
    public PizzaManagementUseCase pizzaManagementUseCase(PizzaRepositoryPort pizzaRepository,
                                                         CategoryRepositoryPort categoryRepository,
                                                         TransactionPort transactionPort,
                                                         CachePort cachePort) {
        return new PizzaManagementService(pizzaRepository, categoryRepository, transactionPort, cachePort);
    }

    @Bean
    public PizzaCatalogUseCase pizzaCatalogUseCase(PizzaManagementUseCase pizzaManagementUseCase,
                                                   CategoryManagementUseCase categoryManagementUseCase,
                                                   PizzaMapper pizzaMapper,
                                                   PizzaIngredientManagementUseCase pizzaIngredientManagementUseCase,
                                                   IngredientManagementUseCase ingredientManagementUseCase,
                                                   SizeManagementUseCase sizeManagementUseCase,
                                                   TransactionPort transactionPort) {
        PizzaRecipeEnricher enricher = new PizzaRecipeEnricher(
                pizzaIngredientManagementUseCase, ingredientManagementUseCase, sizeManagementUseCase);
        PizzaCatalogQueryHandler queryHandler = new PizzaCatalogQueryHandler(
                pizzaManagementUseCase, pizzaMapper, enricher, transactionPort);
        PizzaCatalogCommandHandler commandHandler = new PizzaCatalogCommandHandler(
                pizzaManagementUseCase, categoryManagementUseCase, pizzaMapper, enricher, transactionPort);
        return new PizzaCatalogCoordinator(queryHandler, commandHandler);
    }

    @Bean
    public PromotionManagementUseCase promotionManagementUseCase(PromotionRepositoryPort promotionRepository,
                                                                 PromotionCustomerHistoryPort customerHistoryPort,
                                                                 TransactionPort transactionPort,
                                                                 CachePort cachePort) {
        PromotionCrudHandler crudHandler = new PromotionCrudHandler(
                promotionRepository, transactionPort, cachePort);
        PromotionValidationHandler validationHandler = new PromotionValidationHandler(
                promotionRepository, customerHistoryPort, transactionPort);
        PromotionUsageHandler usageHandler = new PromotionUsageHandler(
                promotionRepository, transactionPort, cachePort);
        return new PromotionCoordinator(crudHandler, validationHandler, usageHandler);
    }
}
