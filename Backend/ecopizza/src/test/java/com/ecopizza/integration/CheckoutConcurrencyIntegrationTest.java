package com.ecopizza.integration;

import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.catalog.domain.port.out.PizzaRepositoryPort;
import com.ecopizza.catalog.domain.port.out.SizeRepositoryPort;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.identity.domain.port.out.UsuarioRepositoryPort;
import com.ecopizza.ordering.application.dto.CheckoutRequestDTO;
import com.ecopizza.ordering.application.dto.OrderDTO;
import com.ecopizza.ordering.application.port.in.CheckoutOrderUseCase;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@DisplayName("Test de Integraci\u00f3n de Concurrencia: Prevenci\u00f3n de Oversell y Bloqueo Pesimista en Checkout")
public class CheckoutConcurrencyIntegrationTest {

    @Autowired
    private CheckoutOrderUseCase checkoutOrderUseCase;

    @Autowired
    private PizzaRepositoryPort pizzaRepository;

    @Autowired
    private SizeRepositoryPort sizeRepository;

    @Autowired
    private UsuarioRepositoryPort usuarioRepository;

    @Test
    @DisplayName("Cuando 2 clientes piden la \u00faltima pizza a la vez, solo uno tiene \u00e9xito y el otro recibe error de stock insuficiente")
    void testDosPersonasPidiendoUltimaPizzaSimultaneamente() throws Exception {
        Usuario user1 = usuarioRepository.findByEmail("cliente_test1@pizzahut.com")
                .orElseGet(() -> {
                    Usuario u = new Usuario();
                    u.setName("Cliente Uno");
                    u.setEmail("cliente_test1@pizzahut.com");
                    u.setPasswordHash("$2a$10$N.ZOmG4byf24u5U5u5u5u.abcdefghijklmnopqrstuvw");
                    u.setRole(Usuario.Role.CUSTOMER);
                    return usuarioRepository.save(u);
                });

        Usuario user2 = usuarioRepository.findByEmail("cliente_test2@pizzahut.com")
                .orElseGet(() -> {
                    Usuario u = new Usuario();
                    u.setName("Cliente Dos");
                    u.setEmail("cliente_test2@pizzahut.com");
                    u.setPasswordHash("$2a$10$N.ZOmG4byf24u5U5u5u5u.abcdefghijklmnopqrstuvw");
                    u.setRole(Usuario.Role.CUSTOMER);
                    return usuarioRepository.save(u);
                });

        Pizza pizza = pizzaRepository.findByDeletedAtIsNull().stream().findFirst()
                .orElseGet(() -> {
                    Pizza p = new Pizza();
                    p.setName("Pizza Concurrencia");
                    p.setPrice(new BigDecimal("35.00"));
                    p.setIsAvailable(true);
                    return pizzaRepository.save(p);
                });

        Size sizeTest = new Size();
        sizeTest.setName("Tamano Concurrencia " + System.currentTimeMillis());
        sizeTest.setExtraCost(BigDecimal.ZERO);
        sizeTest.setRecipeMultiplier(BigDecimal.ONE);
        sizeTest.setStockQuantity(1);
        sizeTest.setMinStock(0);
        sizeTest.setDisplayOrder(99);
        sizeTest = sizeRepository.save(sizeTest);

        Integer sizeId = sizeTest.getId();

        CheckoutRequestDTO req1 = buildCheckoutRequest(user1.getId().intValue(), pizza.getId(), sizeId);
        CheckoutRequestDTO req2 = buildCheckoutRequest(user2.getId().intValue(), pizza.getId(), sizeId);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(1);

        AtomicInteger exitos = new AtomicInteger(0);
        AtomicInteger fallosStock = new AtomicInteger(0);

        Callable<Void> task1 = () -> {
            latch.await();
            try {
                checkoutOrderUseCase.checkout(req1);
                exitos.incrementAndGet();
            } catch (IllegalStateException e) {
                if (e.getMessage() != null && e.getMessage().contains("Stock insuficiente")) {
                    fallosStock.incrementAndGet();
                } else {
                    System.err.println("Task1 IllegalStateException: " + e.getMessage());
                    e.printStackTrace();
                }
            } catch (Exception e) {
                System.err.println("Task1 Exception: " + e.getMessage());
                e.printStackTrace();
            }
            return null;
        };

        Callable<Void> task2 = () -> {
            latch.await();
            try {
                checkoutOrderUseCase.checkout(req2);
                exitos.incrementAndGet();
            } catch (IllegalStateException e) {
                if (e.getMessage() != null && e.getMessage().contains("Stock insuficiente")) {
                    fallosStock.incrementAndGet();
                } else {
                    System.err.println("Task2 IllegalStateException: " + e.getMessage());
                    e.printStackTrace();
                }
            } catch (Exception e) {
                System.err.println("Task2 Exception: " + e.getMessage());
                e.printStackTrace();
            }
            return null;
        };

        Future<Void> f1 = executor.submit(task1);
        Future<Void> f2 = executor.submit(task2);

        latch.countDown();

        f1.get(15, TimeUnit.SECONDS);
        f2.get(15, TimeUnit.SECONDS);
        executor.shutdown();

        assertEquals(1, exitos.get(), "Exactamente uno de los dos pedidos debe tener \u00e9xito");
        assertEquals(1, fallosStock.get(), "El segundo pedido debe ser rechazado por stock insuficiente");

        Size sizeFinal = sizeRepository.findById(sizeId).orElseThrow();
        assertEquals(0, sizeFinal.getStockQuantity(), "El stock final de masa debe ser exactamente 0");
    }

    private CheckoutRequestDTO buildCheckoutRequest(Integer userId, Integer pizzaId, Integer sizeId) {
        CheckoutRequestDTO req = new CheckoutRequestDTO();

        OrderDTO orderDTO = new OrderDTO();
        orderDTO.setUserId(userId);
        orderDTO.setDeliveryType("PICKUP");
        orderDTO.setPaymentMethodId(1);
        orderDTO.setSubtotal(new BigDecimal("35.00"));
        orderDTO.setTotal(new BigDecimal("35.00"));
        orderDTO.setStatus("PENDING");
        req.setOrder(orderDTO);

        CheckoutRequestDTO.CheckoutItemDTO item = new CheckoutRequestDTO.CheckoutItemDTO();
        item.setItemType("PIZZA");
        item.setPizzaId(pizzaId);
        item.setSizeId(sizeId);
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("35.00"));
        item.setLineTotal(new BigDecimal("35.00"));
        req.setItems(List.of(item));

        CheckoutRequestDTO.PaymentDTO payment = new CheckoutRequestDTO.PaymentDTO();
        payment.setPaymentMethodId(1);
        payment.setAmount(new BigDecimal("35.00"));
        payment.setStatus("PAID");
        req.setPayment(payment);

        return req;
    }
}
