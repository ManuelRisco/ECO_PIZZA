package com.ecopizza.billing.application.service;

import com.ecopizza.billing.application.dto.BoletaEmisionDTO;
import com.ecopizza.billing.application.dto.DniLookupDTO;
import com.ecopizza.billing.application.dto.NotaCreditoEmisionDTO;
import com.ecopizza.billing.application.dto.RucLookupDTO;
import com.ecopizza.billing.application.port.in.ElectronicBillingUseCase;
import com.ecopizza.billing.application.port.in.IdentityDocumentLookupUseCase;
import com.ecopizza.billing.application.port.out.BillingCustomerPort;
import com.ecopizza.billing.application.port.out.BillingOrderPort;
import com.ecopizza.billing.application.port.out.BillingSequencePort;
import com.ecopizza.billing.application.port.out.ElectronicBillingProviderPort;
import com.ecopizza.billing.application.port.out.FallbackReceiptPdfGeneratorPort;
import com.ecopizza.billing.application.usecase.ElectronicBillingFacade;
import com.ecopizza.billing.application.usecase.creditnote.EmitCreditNoteUseCase;
import com.ecopizza.billing.application.usecase.pdf.DownloadReceiptPdfUseCase;
import com.ecopizza.billing.application.usecase.pdf.ReceiptPdfMemoryCache;
import com.ecopizza.billing.application.usecase.receipt.EmitElectronicReceiptUseCase;
import com.ecopizza.billing.domain.valueobject.BillingSeriesConfig;
import com.ecopizza.billing.infrastructure.out.nubefact.SimplePdfReceiptGeneratorAdapter;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.ordering.application.dto.OrderCompleteDTO;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.shared.DirectTransactionPort;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ElectronicBillingUseCase - Pruebas unitarias de emisión de boleta, factura, NC y PDF SUNAT")
class SunatServiceTest {

    @Mock
    private BillingOrderPort orderPort;

    @Mock
    private BillingCustomerPort customerPort;

    @Mock
    private IdentityDocumentLookupUseCase identityLookup;

    @Mock
    private ElectronicBillingProviderPort billingProvider;

    @Mock
    private BillingSequencePort billingSequencePort;

    @Mock
    private CachePort cachePort;

    private ElectronicBillingUseCase electronicBillingUseCase;

    @BeforeEach
    void setUp() {
        lenient().when(billingProvider.isConfigured()).thenReturn(false);
        lenient().when(billingProvider.downloadRemotePdf(any())).thenReturn(Optional.empty());

        DirectTransactionPort tx = new DirectTransactionPort();
        ReceiptPdfMemoryCache pdfMemoryCache = new ReceiptPdfMemoryCache();
        BillingSeriesConfig seriesConfig = BillingSeriesConfig.defaults();
        FallbackReceiptPdfGeneratorPort fallbackPdfGenerator = new SimplePdfReceiptGeneratorAdapter(billingSequencePort);

        EmitElectronicReceiptUseCase emitReceiptUseCase = new EmitElectronicReceiptUseCase(
                orderPort, customerPort, identityLookup, billingProvider,
                billingSequencePort, tx, cachePort, pdfMemoryCache, seriesConfig);
        EmitCreditNoteUseCase emitCreditNoteUseCase = new EmitCreditNoteUseCase(
                orderPort, billingProvider, billingSequencePort, tx, pdfMemoryCache, seriesConfig);
        DownloadReceiptPdfUseCase downloadPdfUseCase = new DownloadReceiptPdfUseCase(
                orderPort, billingProvider, fallbackPdfGenerator, emitReceiptUseCase, pdfMemoryCache);

        electronicBillingUseCase = new ElectronicBillingFacade(
                emitReceiptUseCase, emitCreditNoteUseCase, downloadPdfUseCase);
    }

    @Test
    @DisplayName("Debe devolver la boleta existente si ya fue emitida previamente")
    void emitirBoletaYaEmitida() {
        Order order = new Order();
        order.setId(42);
        order.setBoletaEstado("EMITIDA");
        order.setBoletaSerie("BBB1");
        order.setBoletaNumero(15);
        order.setBoletaPdfUrl("https://www.nubefact.com/see_invoice/demo.pdf");
        order.setBoletaClienteDni("76949746");
        order.setBoletaClienteNombre("MANUEL RISCO");
        order.setBoletaTotalGravada(new BigDecimal("46.61"));
        order.setBoletaTotalIgv(new BigDecimal("8.39"));
        order.setTotal(new BigDecimal("55.00"));
        order.setBoletaEmitidaAt(LocalDateTime.now());

        when(orderPort.findOrderById(42)).thenReturn(Optional.of(order));

        BoletaEmisionDTO res = electronicBillingUseCase.emitirBoletaParaPedido(42, null, null);

        assertEquals("BBB1-000015", res.comprobante());
        assertEquals("EMITIDA", res.estado());
        verify(orderPort, never()).saveOrder(any());
        verifyNoInteractions(identityLookup);
    }

    @Test
    @DisplayName("Debe emitir boleta resolviendo titular desde IdentityDocumentLookupUseCase y calculando IGV 18%")
    void emitirBoletaConReniecYDelivery() {
        Order order = new Order();
        order.setId(100);
        order.setUserId(7);
        order.setAddressId(20);
        order.setSubtotal(new BigDecimal("50.00"));
        order.setDeliveryFee(new BigDecimal("5.00"));
        order.setTotal(new BigDecimal("55.00"));

        Usuario usuario = new Usuario();
        usuario.setId(7L);
        usuario.setDni("76949746");
        usuario.setName("Usuario Demo");

        OrderCompleteDTO.OrderItemCompleteDTO pizzaItem = new OrderCompleteDTO.OrderItemCompleteDTO();
        pizzaItem.setId(1);
        pizzaItem.setItemType("PIZZA");
        pizzaItem.setPizzaId(10);
        pizzaItem.setPizzaName("Americana");
        pizzaItem.setSizeName("Grande");
        pizzaItem.setQuantity(2);
        pizzaItem.setUnitPrice(new BigDecimal("25.00"));
        pizzaItem.setLineTotal(new BigDecimal("50.00"));

        when(orderPort.findOrderById(100)).thenReturn(Optional.of(order));
        when(customerPort.findCustomerById(7L)).thenReturn(Optional.of(usuario));
        when(identityLookup.consultarDni("76949746")).thenReturn(
                new DniLookupDTO("76949746", "MANUEL", "RISCO", "GIL", "MANUEL RISCO GIL", "CACHE_RENIEC"));
        when(customerPort.findShippingAddressText(20)).thenReturn(Optional.of("AV. PARDO 123, MIRAFLORES, LIMA"));
        when(billingSequencePort.loadOrderItemsForReceipt(100)).thenReturn(List.of(pizzaItem));
        when(billingSequencePort.determineNextBoletaNumero()).thenReturn(11);
        when(orderPort.saveOrder(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        BoletaEmisionDTO res = electronicBillingUseCase.emitirBoletaParaPedido(100, null, null);

        assertEquals("BBB1-000011", res.comprobante());
        assertEquals("76949746", res.clienteDni());
        assertEquals("MANUEL RISCO GIL", res.clienteNombre());
        assertEquals("AV. PARDO 123, MIRAFLORES, LIMA", res.clienteDireccion());
        assertEquals(new BigDecimal("55.00"), res.totalGravada().add(res.totalIgv()));
        assertEquals("EMITIDA", res.estado());
        verify(identityLookup).consultarDni("76949746");
        verify(orderPort).saveOrder(order);
    }

    @Test
    @DisplayName("Debe generar PDF de respaldo con NIU para productos y ZZ para delivery")
    void generarPdfFallbackConUnidadZZParaDelivery() {
        Order order = new Order();
        order.setId(101);
        order.setBoletaEstado("EMITIDA");
        order.setBoletaSerie("BBB1");
        order.setBoletaNumero(12);
        order.setBoletaPdfUrl("/api/sunat/boleta/order/101/pdf");
        order.setBoletaClienteDni("76949746");
        order.setBoletaClienteNombre("MANUEL RISCO GIL");
        order.setBoletaClienteDireccion("LIMA");
        order.setBoletaTotalGravada(new BigDecimal("46.61"));
        order.setBoletaTotalIgv(new BigDecimal("8.39"));
        order.setDeliveryFee(new BigDecimal("5.00"));
        order.setTotal(new BigDecimal("55.00"));
        order.setBoletaEmitidaAt(LocalDateTime.of(2026, 11, 25, 22, 0));

        OrderCompleteDTO.OrderItemCompleteDTO pizzaItem = new OrderCompleteDTO.OrderItemCompleteDTO();
        pizzaItem.setId(2);
        pizzaItem.setItemType("PIZZA");
        pizzaItem.setPizzaName("Pepperoni");
        pizzaItem.setSizeName("Mediana");
        pizzaItem.setQuantity(1);
        pizzaItem.setLineTotal(new BigDecimal("50.00"));

        when(orderPort.findOrderById(101)).thenReturn(Optional.of(order));
        when(billingSequencePort.loadOrderItemsForReceipt(101)).thenReturn(List.of(pizzaItem));

        byte[] pdf = electronicBillingUseCase.obtenerPdfBoleta(101);
        String pdfText = new String(pdf, StandardCharsets.ISO_8859_1);

        assertTrue(pdfText.startsWith("%PDF-1.4"));
        assertTrue(pdfText.contains("1 NIU"), "Debe usar NIU para productos");
        assertTrue(pdfText.contains("1 ZZ"), "Debe usar ZZ para servicio de delivery");
        assertTrue(pdfText.contains("SERVICIO DE ENTREGA A DOMICILIO"));
    }

    @Test
    @DisplayName("Debe fallar si el pedido no tiene DNI válido al emitir boleta")
    void emitirBoletaSinDniValido() {
        Order order = new Order();
        order.setId(102);
        order.setUserId(99);
        when(orderPort.findOrderById(102)).thenReturn(Optional.of(order));
        when(customerPort.findCustomerById(99L)).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class,
                () -> electronicBillingUseCase.emitirBoletaParaPedido(102, "123", null));
    }

    @Test
    @DisplayName("Debe emitir Nota de Crédito Electrónica BBB1 anulando una Boleta BBB1 emitida y generar su PDF")
    void emitirNotaCreditoBBB1HaciaBoletaEmitida() {
        Order order = new Order();
        order.setId(205);
        order.setStatus(Order.OrderStatus.CANCELLED);
        order.setBoletaSerie("BBB1");
        order.setBoletaNumero(15);
        order.setBoletaEstado("EMITIDA");
        order.setBoletaClienteDni("76949746");
        order.setBoletaClienteNombre("MANUEL RISCO GIL");
        order.setBoletaClienteDireccion("AV. PARDO 123, MIRAFLORES, LIMA");
        order.setBoletaTotalGravada(new BigDecimal("46.61"));
        order.setBoletaTotalIgv(new BigDecimal("8.39"));
        order.setDeliveryFee(new BigDecimal("5.00"));
        order.setTotal(new BigDecimal("55.00"));

        OrderCompleteDTO.OrderItemCompleteDTO pizzaItem = new OrderCompleteDTO.OrderItemCompleteDTO();
        pizzaItem.setId(9);
        pizzaItem.setItemType("PIZZA");
        pizzaItem.setPizzaId(1);
        pizzaItem.setPizzaName("Pepperoni");
        pizzaItem.setSizeName("Familiar");
        pizzaItem.setQuantity(1);
        pizzaItem.setLineTotal(new BigDecimal("50.00"));

        when(orderPort.findOrderById(205)).thenReturn(Optional.of(order));
        when(billingSequencePort.loadOrderItemsForReceipt(205)).thenReturn(List.of(pizzaItem));
        when(billingSequencePort.determineNextNotaCreditoNumero("BBB1")).thenReturn(1);
        when(orderPort.saveOrder(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        NotaCreditoEmisionDTO nc = electronicBillingUseCase.emitirNotaCreditoParaPedido(205, "Cliente cancel\u00f3 el pedido");

        assertEquals("BBB1", nc.serie());
        assertEquals("BBB1-000001", nc.comprobante());
        assertEquals("BBB1-000015", nc.boletaModificadaComprobante());
        assertEquals(1, nc.tipoNota());
        assertEquals("EMITIDA", nc.estado());
        assertEquals("ANULADA_NC", order.getBoletaEstado());
        assertEquals("BBB1", order.getNcSerie());
        assertEquals(1, order.getNcNumero());

        byte[] pdf = electronicBillingUseCase.obtenerPdfNotaCredito(205);
        String pdfText = new String(pdf, StandardCharsets.ISO_8859_1);
        assertTrue(pdfText.startsWith("%PDF-1.4"));
        assertTrue(pdfText.contains("NOTA DE CREDITO ELECTRONICA: BBB1-000001"));
        assertTrue(pdfText.contains("BOLETA DE VENTA ELECTRONICA BBB1-000015"));
    }

    @Test
    @DisplayName("Debe emitir Nota de Crédito Electrónica FFF1 anulando una Factura FFF1 emitida y generar su PDF")
    void emitirNotaCreditoFFF1HaciaFacturaEmitida() {
        Order order = new Order();
        order.setId(207);
        order.setStatus(Order.OrderStatus.CANCELLED);
        order.setBoletaTipoComprobante(1);
        order.setBoletaSerie("FFF1");
        order.setBoletaNumero(8);
        order.setBoletaEstado("EMITIDA");
        order.setBoletaClienteDni("20538225763");
        order.setBoletaClienteNombre("ECOPIZZA S.A.C.");
        order.setBoletaClienteDireccion("AV. JAVIER PRADO 4200 - LIMA");
        order.setBoletaTotalGravada(new BigDecimal("46.61"));
        order.setBoletaTotalIgv(new BigDecimal("8.39"));
        order.setTotal(new BigDecimal("55.00"));

        OrderCompleteDTO.OrderItemCompleteDTO pizzaItem = new OrderCompleteDTO.OrderItemCompleteDTO();
        pizzaItem.setId(10);
        pizzaItem.setItemType("PIZZA");
        pizzaItem.setPizzaId(1);
        pizzaItem.setPizzaName("Americana");
        pizzaItem.setQuantity(1);
        pizzaItem.setLineTotal(new BigDecimal("55.00"));

        when(orderPort.findOrderById(207)).thenReturn(Optional.of(order));
        when(billingSequencePort.loadOrderItemsForReceipt(207)).thenReturn(List.of(pizzaItem));
        when(billingSequencePort.determineNextNotaCreditoNumero("FFF1")).thenReturn(1);
        when(orderPort.saveOrder(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));

        NotaCreditoEmisionDTO nc = electronicBillingUseCase.emitirNotaCreditoParaPedido(207, "Anulaci\u00f3n de factura");

        assertEquals("FFF1", nc.serie());
        assertEquals("FFF1-000001", nc.comprobante());
        assertEquals("FFF1-000008", nc.boletaModificadaComprobante());
        assertEquals("ANULADA_NC", order.getBoletaEstado());

        byte[] pdf = electronicBillingUseCase.obtenerPdfNotaCredito(207);
        String pdfText = new String(pdf, StandardCharsets.ISO_8859_1);
        assertTrue(pdfText.contains("NOTA DE CREDITO ELECTRONICA: FFF1-000001"));
        assertTrue(pdfText.contains("FACTURA ELECTRONICA FFF1-000008"));
    }

    @Test
    @DisplayName("Debe rechazar Nota de Crédito si el pedido no tiene Boleta emitida")
    void rechazarNotaCreditoSinBoletaEmitida() {
        Order order = new Order();
        order.setId(206);
        order.setStatus(Order.OrderStatus.CANCELLED);
        order.setBoletaEstado("ANULADA_SIN_EMISION");

        when(orderPort.findOrderById(206)).thenReturn(Optional.of(order));

        assertThrows(BadRequestException.class,
                () -> electronicBillingUseCase.emitirNotaCreditoParaPedido(206, "Cancelado"));
    }

    @Test
    @DisplayName("Debe emitir Factura Electrónica FFF1 con RUC, guardar RUC en usuario y generar PDF de Factura")
    void emitirFacturaFFF1ConRucYGuardarEnUsuario() {
        Order order = new Order();
        order.setId(301);
        order.setUserId(15);
        order.setSubtotal(new BigDecimal("50.00"));
        order.setDeliveryFee(new BigDecimal("5.00"));
        order.setTotal(new BigDecimal("55.00"));

        Usuario usuario = new Usuario();
        usuario.setId(15L);
        usuario.setName("Empresa Demo");

        OrderCompleteDTO.OrderItemCompleteDTO pizzaItem = new OrderCompleteDTO.OrderItemCompleteDTO();
        pizzaItem.setId(1);
        pizzaItem.setItemType("PIZZA");
        pizzaItem.setPizzaId(10);
        pizzaItem.setPizzaName("Americana");
        pizzaItem.setSizeName("Grande");
        pizzaItem.setQuantity(1);
        pizzaItem.setLineTotal(new BigDecimal("50.00"));

        when(orderPort.findOrderById(301)).thenReturn(Optional.of(order));
        when(customerPort.findCustomerById(15L)).thenReturn(Optional.of(usuario));
        when(identityLookup.consultarRuc("20538225763")).thenReturn(
                new RucLookupDTO("20538225763", "ECOPIZZA S.A.C.", "AV. JAVIER PRADO 4200 - LIMA",
                        "ACTIVO", "HABIDO", "SURCO", "LIMA", "LIMA", "CACHE_SUNAT"));
        when(billingSequencePort.loadOrderItemsForReceipt(301)).thenReturn(List.of(pizzaItem));
        when(billingSequencePort.determineNextFacturaNumero("FFF1")).thenReturn(1);
        when(orderPort.saveOrder(any(Order.class))).thenAnswer(inv -> inv.getArgument(0));
        when(customerPort.saveCustomer(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        BoletaEmisionDTO res = electronicBillingUseCase.emitirComprobanteParaPedido(301, 1, "20538225763", null, null, true);

        assertEquals("FFF1", res.serie());
        assertEquals("FFF1-000001", res.comprobante());
        assertEquals("20538225763", res.clienteDni());
        assertEquals("ECOPIZZA S.A.C.", res.clienteNombre());
        assertEquals("AV. JAVIER PRADO 4200 - LIMA", res.clienteDireccion());
        assertEquals(1, order.getBoletaTipoComprobante());
        assertEquals("20538225763", usuario.getRuc());
        assertTrue(Boolean.TRUE.equals(usuario.getRucVerified()));
        assertTrue(Boolean.TRUE.equals(usuario.getAgeVerified()));

        byte[] pdf = electronicBillingUseCase.obtenerPdfBoleta(301);
        String pdfText = new String(pdf, StandardCharsets.ISO_8859_1);
        assertTrue(pdfText.contains("FACTURA ELECTRONICA: FFF1-000001"));
        assertTrue(pdfText.contains("RUC Cliente: 20538225763"));
        assertTrue(pdfText.contains("Razon Social: ECOPIZZA S.A.C."));
    }

    @Test
    @DisplayName("Debe exigir aceptación condicional de titularidad RUC y mayoría de edad para Factura FFF1")
    void rechazarFacturaSinAceptacionCondicionalRuc() {
        Order order = new Order();
        order.setId(302);
        order.setUserId(16);

        Usuario usuario = new Usuario();
        usuario.setId(16L);
        usuario.setRucVerified(false);

        when(orderPort.findOrderById(302)).thenReturn(Optional.of(order));
        when(customerPort.findCustomerById(16L)).thenReturn(Optional.of(usuario));

        assertThrows(BadRequestException.class,
                () -> electronicBillingUseCase.emitirComprobanteParaPedido(302, 1, "20538225763", "EMPRESA SAC", "LIMA", false));
    }
}
