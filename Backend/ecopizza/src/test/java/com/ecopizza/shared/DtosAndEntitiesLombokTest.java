package com.ecopizza.shared;

import com.ecopizza.billing.domain.model.CreditNoteInfo;
import com.ecopizza.billing.domain.model.ElectronicReceiptInfo;
import com.ecopizza.catalog.domain.model.FavoriteId;
import com.ecopizza.catalog.domain.model.Ingredient;
import com.ecopizza.catalog.domain.model.Pizza;
import com.ecopizza.catalog.domain.model.PizzaIngredient;
import com.ecopizza.catalog.domain.model.PizzaIngredientId;
import com.ecopizza.catalog.domain.model.Size;
import com.ecopizza.identity.application.dto.PasswordResetRequestResultDTO;
import com.ecopizza.identity.domain.model.AuditLog;
import com.ecopizza.ordering.application.dto.OrderDTO;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.payments.application.dto.MercadoPagoConfigDTO;
import com.ecopizza.payments.application.port.in.PaymentMethodManagementUseCase;
import com.ecopizza.payments.application.port.out.PaymentCustomerPort;
import com.ecopizza.payments.application.port.out.PaymentGatewayClientPort;
import com.ecopizza.payments.application.usecase.gateway.ProcessMercadoPagoUseCase;
import com.ecopizza.shared.settings.application.dto.DeliveryFeeConfigDTO;
import com.ecopizza.shared.settings.application.port.out.StoreSettingsRepositoryPort;
import com.ecopizza.shared.settings.application.usecase.ManageStoreSettingsUseCase;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Verificaci\u00f3n de DTOs consolidados, entidades y agregados de dominio")
class DtosAndEntitiesLombokTest {

    @Mock
    private StoreSettingsRepositoryPort storeSettingsRepositoryPort;

    @Mock
    private PaymentCustomerPort paymentCustomerPort;

    @Mock
    private PaymentMethodManagementUseCase paymentMethodService;

    @Mock
    private PaymentGatewayClientPort paymentGatewayClientPort;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    @DisplayName("DeliveryFeeConfigDTO omite message en GET y lo incluye en PUT con withMessage")
    void deliveryFeeConfigDtoJsonCompatibility() throws Exception {
        DeliveryFeeConfigDTO getDto = new DeliveryFeeConfigDTO(new BigDecimal("7.50"), "PEN", null);
        JsonNode getJson = objectMapper.readTree(objectMapper.writeValueAsString(getDto));

        assertEquals(0, new BigDecimal("7.50").compareTo(getJson.get("deliveryFee").decimalValue()));
        assertEquals("PEN", getJson.get("currency").asText());
        assertTrue(getJson.has("updatedAt"));
        assertFalse(getJson.has("message"), "GET no debe incluir message cuando es null");

        DeliveryFeeConfigDTO putDto = getDto.withMessage("Costo de delivery actualizado correctamente");
        JsonNode putJson = objectMapper.readTree(objectMapper.writeValueAsString(putDto));
        assertEquals("Costo de delivery actualizado correctamente", putJson.get("message").asText());
    }

    @Test
    @DisplayName("ManageStoreSettingsUseCase usa DeliveryFeeConfigDTO al actualizar tarifa")
    void storeSettingsServiceReturnsDto() {
        ManageStoreSettingsUseCase service = new ManageStoreSettingsUseCase(storeSettingsRepositoryPort);

        DeliveryFeeConfigDTO updated = service.updateDeliveryFee(new BigDecimal("8.5"));
        verify(storeSettingsRepositoryPort).upsertDeliveryFee(new BigDecimal("8.50"));
        assertEquals(new BigDecimal("8.50"), updated.deliveryFee());
        assertEquals("PEN", updated.currency());
        assertNotNull(updated.updatedAt());
        assertNull(updated.message());
    }

    @Test
    @DisplayName("ProcessMercadoPagoUseCase devuelve MercadoPagoConfigDTO tipado")
    void mercadoPagoServiceReturnsConfigDto() {
        when(paymentGatewayClientPort.isConfigured()).thenReturn(true);
        when(paymentGatewayClientPort.getPublicKey()).thenReturn("TEST-public-key-123");
        when(paymentGatewayClientPort.isSandboxMode()).thenReturn(true);

        ProcessMercadoPagoUseCase service = new ProcessMercadoPagoUseCase(
                paymentCustomerPort, paymentMethodService, paymentGatewayClientPort);

        MercadoPagoConfigDTO cfg = service.obtenerConfiguracionPublica();
        assertTrue(cfg.configured());
        assertEquals("TEST-public-key-123", cfg.publicKey());
        assertTrue(cfg.sandboxMode());
        assertEquals("PEN", cfg.currency());
        assertEquals("es-PE", cfg.locale());
        assertEquals(List.of("CARD", "YAPE"), cfg.supportedGateways());
    }

    @Test
    @DisplayName("PasswordResetRequestResultDTO excluye message del JSON manteniendo el dato interno")
    void passwordResetResultJsonOmitsInternalMessage() throws Exception {
        PasswordResetRequestResultDTO dto = new PasswordResetRequestResultDTO(true, "ma***l@gmail.com", 15, "Enviado");
        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(dto));

        assertTrue(json.get("emailSent").asBoolean());
        assertEquals("ma***l@gmail.com", json.get("maskedEmail").asText());
        assertEquals(15, json.get("expirationMinutes").asInt());
        assertFalse(json.has("message"));
        assertEquals("Enviado", dto.message());
    }

    @Test
    @DisplayName("Entidades de dominio puras preservan getters/setters, builders, equals/hashCode y propiedades JSON")
    void lombokEntitiesCompatibility() throws Exception {
        AuditLog audit = AuditLog.builder()
                .userId(10)
                .actionType(AuditLog.ActionType.CREATE)
                .description("Test")
                .build();
        assertEquals(10, audit.getUserId());
        assertEquals(AuditLog.Status.SUCCESS, audit.getStatus());
        assertNotNull(audit.getCreatedAt());

        assertEquals(new FavoriteId(1, 2), new FavoriteId(1, 2));
        assertEquals(new FavoriteId(1, 2).hashCode(), new FavoriteId(1, 2).hashCode());
        assertEquals(new PizzaIngredientId(3, 4), new PizzaIngredientId(3, 4));
        assertEquals(new PizzaIngredientId(3, 4).hashCode(), new PizzaIngredientId(3, 4).hashCode());

        Ingredient ing = new Ingredient();
        ing.setAvailable(false);
        ing.setAllowAsExtra(false);
        assertFalse(ing.isAvailable());
        assertFalse(ing.isAllowAsExtra());

        Size size = new Size();
        size.setStockQuantity(null);
        size.setMinStock(null);
        assertEquals(0, size.getStockQuantity());
        assertEquals(0, size.getMinStock());

        Pizza pizza = new Pizza();
        pizza.setName("Americana");
        pizza.setIsAvailable(true);
        pizza.setIsPopular(false);
        pizza.setCreatedAt(null);
        pizza.setUpdatedAt(null);
        JsonNode pizzaJson = objectMapper.readTree(objectMapper.writeValueAsString(pizza));
        assertTrue(pizzaJson.has("isAvailable"));
        assertTrue(pizzaJson.has("isPopular"));
        assertFalse(pizzaJson.has("available"), "No debe duplicarse la propiedad JSON 'available'");
        assertFalse(pizzaJson.has("popular"), "No debe duplicarse la propiedad JSON 'popular'");

        PizzaIngredient pi = new PizzaIngredient();
        pi.setIsDefault(true);
        pi.setCreatedAt(null);
        JsonNode piJson = objectMapper.readTree(objectMapper.writeValueAsString(pi));
        assertTrue(piJson.has("isDefault"));
        assertFalse(piJson.has("default"), "No debe duplicarse la propiedad JSON 'default'");
    }

    @Test
    @DisplayName("Order puro inicializa ElectronicReceiptInfo/CreditNoteInfo perezosamente y OrderDTO serializa plano")
    void orderEmbeddedReceiptAndCreditNoteLazyInitAndFlatJson() throws Exception {
        Order order = new Order();
        order.setId(501);
        order.setReceipt(null);
        order.setCreditNote(null);

        Field receiptField = Order.class.getDeclaredField("receipt");
        receiptField.setAccessible(true);
        receiptField.set(order, null);
        Field creditNoteField = Order.class.getDeclaredField("creditNote");
        creditNoteField.setAccessible(true);
        creditNoteField.set(order, null);

        assertFalse(Boolean.TRUE.equals(order.getWantsBoleta()));
        order.setWantsBoleta(true);
        order.setBoletaTipoComprobante(3);
        order.setBoletaSerie("BBB1");
        order.setBoletaNumero(7);
        order.setBoletaEstado("EMITIDA");
        order.setNcSerie("BBB1");
        order.setNcNumero(2);
        order.setNcEstado("EMITIDA");

        ElectronicReceiptInfo receiptInfo = order.getReceipt();
        CreditNoteInfo creditNoteInfo = order.getCreditNote();
        assertEquals("BBB1-000007", receiptInfo.getFormattedComprobante());
        assertTrue(receiptInfo.isIssued());
        assertFalse(receiptInfo.isFactura());
        assertEquals("BBB1-000002", creditNoteInfo.getFormattedComprobante());
        assertTrue(creditNoteInfo.isIssued());

        receiptInfo.setBoletaTipoComprobante(1);
        receiptInfo.setBoletaSerie("FFF1");
        assertTrue(receiptInfo.isFactura());
        receiptInfo.setBoletaTipoComprobante(3);
        receiptInfo.setBoletaSerie("BBB1");

        OrderDTO dto = new OrderDTO(order);
        ObjectMapper mapper = new ObjectMapper().findAndRegisterModules();
        JsonNode orderJson = mapper.readTree(mapper.writeValueAsString(dto));
        assertFalse(orderJson.has("receipt"), "El objeto interno 'receipt' no debe exponerse anidado en JSON");
        assertFalse(orderJson.has("creditNote"), "El objeto interno 'creditNote' no debe exponerse anidado en JSON");
        assertEquals("BBB1", orderJson.get("boletaSerie").asText());
        assertEquals(7, orderJson.get("boletaNumero").asInt());
        assertEquals("BBB1", orderJson.get("ncSerie").asText());
        assertEquals(2, orderJson.get("ncNumero").asInt());
    }
}
