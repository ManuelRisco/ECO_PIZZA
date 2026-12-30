package com.ecopizza.integration;

import com.ecopizza.catalog.application.port.in.CategoryManagementUseCase;
import com.ecopizza.catalog.application.port.in.IngredientManagementUseCase;
import com.ecopizza.catalog.application.port.in.PizzaManagementUseCase;
import com.ecopizza.catalog.application.port.in.SizeManagementUseCase;
import com.ecopizza.catalog.domain.model.Category;
import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.PizzaIngredient;
import com.ecopizza.catalog.domain.model.PizzaIngredientId;
import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.catalog.domain.port.out.PizzaIngredientRepositoryPort;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
@DisplayName("Test de Integraci\u00f3n del M\u00f3dulo 2: Cat\u00e1logo de Pizzas, Insumos y Recetario")
public class CatalogAndRecipeModuleIntegrationTest {

    @Autowired
    private CategoryManagementUseCase categoryService;

    @Autowired
    private IngredientManagementUseCase ingredientService;

    @Autowired
    private SizeManagementUseCase sizeService;

    @Autowired
    private PizzaManagementUseCase pizzaService;

    @Autowired
    private PizzaIngredientRepositoryPort pizzaIngredientRepository;

    @Test
    @DisplayName("Flujo completo: Crear categor\u00eda, ingredientes, tama\u00f1o con multiplicador, pizza y vincular receta t\u00e9cnica")
    void testCatalogAndRecipeFlow() {
        Category cat = new Category();
        cat.setName("Gourmet Test " + System.currentTimeMillis());
        cat.setDescription("Categor\u00eda gourmet para pruebas");
        Category catGuardada = categoryService.crearCategoria(cat);
        assertNotNull(catGuardada.getId());

        Ingredient salsa = new Ingredient();
        salsa.setName("Salsa Trufada " + System.currentTimeMillis());
        salsa.setUnit("g");
        salsa.setUnitCost(new BigDecimal("0.08"));
        salsa.setStockQuantity(new BigDecimal("5000.00"));
        salsa.setMinStock(new BigDecimal("500.00"));
        Ingredient salsaGuardada = ingredientService.crearIngrediente(salsa);
        assertNotNull(salsaGuardada.getId());

        Ingredient queso = new Ingredient();
        queso.setName("Mozzarella B\u00fafala " + System.currentTimeMillis());
        queso.setUnit("g");
        queso.setUnitCost(new BigDecimal("0.06"));
        queso.setStockQuantity(new BigDecimal("8000.00"));
        queso.setMinStock(new BigDecimal("1000.00"));
        Ingredient quesoGuardado = ingredientService.crearIngrediente(queso);
        assertNotNull(quesoGuardado.getId());

        Size sizeFamiliar = new Size();
        sizeFamiliar.setName("Familiar Test " + System.currentTimeMillis());
        sizeFamiliar.setExtraCost(new BigDecimal("15.00"));
        sizeFamiliar.setRecipeMultiplier(new BigDecimal("2.00"));
        sizeFamiliar.setStockQuantity(30);
        sizeFamiliar.setMinStock(5);
        sizeFamiliar.setDisplayOrder(10);
        Size sizeGuardado = sizeService.crearSize(sizeFamiliar);
        assertNotNull(sizeGuardado.getId());
        assertEquals(new BigDecimal("2.00"), sizeGuardado.getRecipeMultiplier());

        Pizza pizza = new Pizza();
        pizza.setName("Pizza B\u00fafala Deluxe " + System.currentTimeMillis());
        pizza.setDescription("Deliciosa pizza preparada con mozzarella de b\u00fafala y salsa trufada");
        pizza.setPrice(new BigDecimal("45.00"));
        pizza.setCategory(catGuardada);
        pizza.setIsAvailable(true);
        pizza.setIsPopular(true);
        Pizza pizzaGuardada = pizzaService.crearPizza(pizza);
        assertNotNull(pizzaGuardada.getId());

        PizzaIngredient pi1 = new PizzaIngredient();
        pi1.setId(new PizzaIngredientId(pizzaGuardada.getId(), salsaGuardada.getId()));
        pi1.setPizza(pizzaGuardada);
        pi1.setIngredient(salsaGuardada);
        pi1.setQuantity(new BigDecimal("80.00"));
        pizzaIngredientRepository.save(pi1);

        PizzaIngredient pi2 = new PizzaIngredient();
        pi2.setId(new PizzaIngredientId(pizzaGuardada.getId(), quesoGuardado.getId()));
        pi2.setPizza(pizzaGuardada);
        pi2.setIngredient(quesoGuardado);
        pi2.setQuantity(new BigDecimal("150.00"));
        pizzaIngredientRepository.save(pi2);

        List<PizzaIngredient> receta = pizzaIngredientRepository.findByPizzaId(pizzaGuardada.getId());
        assertEquals(2, receta.size());

        assertTrue(pizzaGuardada.getPrice().compareTo(new BigDecimal("15.40")) > 0);
    }
}
