package com.ecopizza.notifications.application.service;

import com.ecopizza.notifications.application.dto.OrderEmailDispatchResultDTO;
import com.ecopizza.notifications.application.dto.StockAlertDTO;
import com.ecopizza.notifications.application.port.in.OrderNotificationUseCase;
import com.ecopizza.notifications.application.port.in.StockAlertNotificationUseCase;
import com.ecopizza.notifications.application.port.out.EmailSenderPort;
import com.ecopizza.notifications.application.port.out.EmailTemplatePort;
import com.ecopizza.notifications.application.port.out.NotificationRecipientPort;
import com.ecopizza.notifications.application.port.out.StockAlertStorePort;
import com.ecopizza.notifications.application.usecase.email.AuthEmailHandler;
import com.ecopizza.notifications.application.usecase.email.NotificationEmailCoordinator;
import com.ecopizza.notifications.application.usecase.email.OrderAndBillingEmailHandler;
import com.ecopizza.notifications.application.usecase.stockalert.StockAlertBatchService;
import com.ecopizza.notifications.infrastructure.out.mail.SmtpEmailSenderAdapter;
import com.ecopizza.notifications.infrastructure.out.mail.template.MonochromeEmailTemplateAdapter;
import com.ecopizza.ordering.application.dto.OrderCompleteDTO;
import com.ecopizza.ordering.application.port.out.OrderReadPort;
import com.ecopizza.shared.DirectAsyncTaskPort;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Pruebas Unitarias para NotificationEmailCoordinator y Ventana de Consolidacion de Stock")
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    @Mock
    private NotificationRecipientPort recipientPort;

    @Mock
    private OrderReadPort orderReadPort;

    @Mock
    private StockAlertStorePort stockAlertStorePort;

    private OrderNotificationUseCase emailService;
    private DirectAsyncTaskPort asyncTaskPort;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        ObjectProvider<JavaMailSender> mailSenderProvider = mock(ObjectProvider.class);
        lenient().when(mailSenderProvider.getIfAvailable()).thenReturn(mailSender);
        EmailSenderPort emailSenderPort = new SmtpEmailSenderAdapter(mailSenderProvider);
        ReflectionTestUtils.setField(emailSenderPort, "mailEnabled", true);
        ReflectionTestUtils.setField(emailSenderPort, "configuredFrom", "sistema.prueba@gmail.com");
        ReflectionTestUtils.setField(emailSenderPort, "mailUsername", "sistema.prueba@gmail.com");

        EmailTemplatePort templatePort = new MonochromeEmailTemplateAdapter();
        asyncTaskPort = new DirectAsyncTaskPort();
        OrderAndBillingEmailHandler orderAndBillingHandler = new OrderAndBillingEmailHandler(
                emailSenderPort, recipientPort, orderReadPort, templatePort, null);
        AuthEmailHandler authHandler = new AuthEmailHandler(emailSenderPort, templatePort);
        emailService = new NotificationEmailCoordinator(orderAndBillingHandler, authHandler, asyncTaskPort);
    }

    @Test
    @DisplayName("Enviar correo de pedido al cliente y administradores retornando confirmacion emailSent")
    void testSendOrderCreatedEmailsToCustomerAndAdmins() throws Exception {
        when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));
        when(recipientPort.findActiveAdminEmails()).thenReturn(List.of("admin.prueba@gmail.com"));

        OrderCompleteDTO order = baseOrderDto(105);
        OrderCompleteDTO.OrderItemCompleteDTO item = new OrderCompleteDTO.OrderItemCompleteDTO();
        item.setId(501);
        item.setItemType("PIZZA");
        item.setPizzaId(1);
        item.setPizzaName("Pepperoni Especial");
        item.setSizeId(2);
        item.setSizeName("Familiar");
        item.setQuantity(1);
        item.setUnitPrice(new BigDecimal("45.00"));
        item.setLineTotal(new BigDecimal("45.00"));
        order.setItems(List.of(item));

        when(orderReadPort.findCompleteOrderById(105)).thenReturn(Optional.of(order));

        OrderEmailDispatchResultDTO result = emailService.sendOrderCreatedEmails(105);

        assertTrue(result.customerEmailSent());
        assertEquals("carlos.cliente@gmail.com", result.customerEmail());
        assertTrue(result.adminEmailSent());
        assertEquals(1, result.adminRecipientsCount());

        ArgumentCaptor<MimeMessage> msgCaptor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(2)).send(msgCaptor.capture());

        List<MimeMessage> sentMessages = msgCaptor.getAllValues();
        assertEquals("carlos.cliente@gmail.com", sentMessages.get(0).getAllRecipients()[0].toString());
        assertTrue(sentMessages.get(0).getSubject().contains("#105"));
        assertTrue(sentMessages.get(0).getSubject().contains("Eco Pizza"));
        assertFalse(sentMessages.get(0).getSubject().toLowerCase().contains("pizza hut"));
        assertTrue(sentMessages.get(0).getFrom()[0].toString().contains("Eco Pizza"));
        assertSeriousMonochromeHtml(extractHtml(sentMessages.get(0)));

        assertEquals("admin.prueba@gmail.com", sentMessages.get(1).getAllRecipients()[0].toString());
        assertTrue(sentMessages.get(1).getSubject().contains("#105"));
        assertTrue(sentMessages.get(1).getSubject().contains("Eco Pizza"));
        assertFalse(sentMessages.get(1).getSubject().toLowerCase().contains("pizza hut"));
        assertTrue(sentMessages.get(1).getFrom()[0].toString().contains("Eco Pizza"));
        assertSeriousMonochromeHtml(extractHtml(sentMessages.get(1)));
    }

    @Test
    @DisplayName("Enviar correo de recuperacion y confirmacion de contrasena con marca Eco Pizza")
    void testPasswordResetAndChangedEmailsUseEcoPizzaBranding() throws Exception {
        when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));

        boolean sent = emailService.sendPasswordResetEmail("cliente@gmail.com", "Ana Perez", "482910", 15);
        assertTrue(sent);
        emailService.sendPasswordChangedConfirmationEmailAsync("cliente@gmail.com", "Ana Perez");

        ArgumentCaptor<MimeMessage> msgCaptor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(2)).send(msgCaptor.capture());

        for (MimeMessage msg : msgCaptor.getAllValues()) {
            assertTrue(msg.getSubject().contains("Eco Pizza"));
            assertFalse(msg.getSubject().toLowerCase().contains("pizza hut"));
            assertTrue(msg.getFrom()[0].toString().contains("Eco Pizza"));
            assertSeriousMonochromeHtml(extractHtml(msg));
        }
    }

    @Test
    @DisplayName("Consolidar multiples productos en alerta durante ventana de 60s y enviar 1 solo correo conjunto")
    void testOneMinuteBatchConsolidationSendsSingleCombinedEmail() throws Exception {
        when(stockAlertStorePort.isAvailable()).thenReturn(true);

        StockAlertNotificationUseCase batchService = new StockAlertBatchService(
                stockAlertStorePort, emailService, asyncTaskPort, 60);

        when(stockAlertStorePort.findOldestPendingAgeSeconds()).thenReturn(25);
        int sentEarly = batchService.processPendingAlerts(false);
        assertEquals(0, sentEarly);
        verify(mailSender, never()).send(any(MimeMessage.class));

        when(stockAlertStorePort.findOldestPendingAgeSeconds()).thenReturn(62);
        when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));
        when(recipientPort.findActiveAdminEmails()).thenReturn(List.of("admin.inventario@gmail.com"));

        StockAlertDTO alert1 = new StockAlertDTO();
        alert1.setId(10);
        alert1.setItemType("INGREDIENT");
        alert1.setItemId(3);
        alert1.setItemName("Queso Mozzarella");
        alert1.setUnit("g");
        alert1.setNewStock(new BigDecimal("200.00"));
        alert1.setMinStock(new BigDecimal("500.00"));
        alert1.setAlertLevel("LOW_STOCK");

        StockAlertDTO alert2 = new StockAlertDTO();
        alert2.setId(11);
        alert2.setItemType("EXTRA");
        alert2.setItemId(2);
        alert2.setItemName("Inca Kola 1.5L");
        alert2.setUnit("und");
        alert2.setNewStock(BigDecimal.ZERO);
        alert2.setMinStock(new BigDecimal("5.00"));
        alert2.setAlertLevel("OUT_OF_STOCK");

        when(stockAlertStorePort.findPendingAlerts(200)).thenReturn(List.of(alert1, alert2));

        int dispatchedProducts = batchService.processPendingAlerts(false);

        assertEquals(2, dispatchedProducts);
        ArgumentCaptor<MimeMessage> stockCaptor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(1)).send(stockCaptor.capture());
        assertSeriousMonochromeHtml(extractHtml(stockCaptor.getValue()));
        verify(stockAlertStorePort, times(1)).markAlertsSent(eq(List.of(10, 11)), contains("admin.inventario@gmail.com"));
    }

    @Test
    @DisplayName("Correos de Boleta emitida y pendiente mantienen diseno monocromo serio")
    void testBoletaEmailUsesMonochromeStyleForEmittedAndPending() throws Exception {
        when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));

        OrderCompleteDTO emittedOrder = baseOrderDto(201);
        emittedOrder.setWantsBoleta(true);
        emittedOrder.setBoletaTipoComprobante(2);
        emittedOrder.setBoletaSerie("BBB1");
        emittedOrder.setBoletaNumero(42);
        emittedOrder.setBoletaComprobante("BBB1-000042");
        emittedOrder.setBoletaEstado("EMITIDA");
        emittedOrder.setBoletaClienteDni("44556677");
        emittedOrder.setBoletaClienteNombre("Carlos Cliente");
        emittedOrder.setBoletaTotalGravada(new BigDecimal("42.37"));
        emittedOrder.setBoletaTotalIgv(new BigDecimal("7.63"));
        emittedOrder.setBoletaHash("abc123hash");
        emittedOrder.setBoletaPdfUrl("https://eco-pizza.test/boleta.pdf");

        OrderCompleteDTO pendingOrder = baseOrderDto(202);
        pendingOrder.setWantsBoleta(true);
        pendingOrder.setBoletaTipoComprobante(2);
        pendingOrder.setBoletaNumero(null);
        pendingOrder.setBoletaEstado("PENDIENTE_ENTREGA");
        pendingOrder.setBoletaClienteDni("44556677");
        pendingOrder.setBoletaClienteNombre("Carlos Cliente");

        when(orderReadPort.findCompleteOrderById(201)).thenReturn(Optional.of(emittedOrder));
        when(orderReadPort.findCompleteOrderById(202)).thenReturn(Optional.of(pendingOrder));

        assertTrue(emailService.sendBoletaEmailForOrder(201));

        when(recipientPort.findActiveAdminEmails()).thenReturn(List.of("admin.prueba@gmail.com"));
        OrderEmailDispatchResultDTO pendingResult = emailService.sendOrderCreatedEmails(202);
        assertTrue(pendingResult.customerEmailSent());

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(3)).send(captor.capture());

        MimeMessage emittedMsg = captor.getAllValues().get(0);
        assertTrue(emittedMsg.getSubject().contains("BBB1-000042"));
        assertTrue(emittedMsg.getSubject().contains("#201"));
        String emittedHtml = extractHtml(emittedMsg);
        assertSeriousMonochromeHtml(emittedHtml);
        assertTrue(emittedHtml.contains("BBB1-000042"));
        assertTrue(emittedHtml.contains("Descargar Boleta de Venta Electr\u00f3nica (PDF)"));

        MimeMessage pendingMsg = captor.getAllValues().get(1);
        String pendingHtml = extractHtml(pendingMsg);
        assertSeriousMonochromeHtml(pendingHtml);
        assertTrue(pendingHtml.contains("Comprobante electr\u00f3nico pendiente de emisi\u00f3n"));
    }

    @Test
    @DisplayName("Correo de Nota de Credito FFF1 mantiene diseno monocromo serio")
    void testNotaCreditoEmailUsesMonochromeStyle() throws Exception {
        when(mailSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));

        OrderCompleteDTO ncOrder = baseOrderDto(305);
        ncOrder.setWantsBoleta(true);
        ncOrder.setBoletaTipoComprobante(1);
        ncOrder.setBoletaSerie("FFF1");
        ncOrder.setBoletaNumero(12);
        ncOrder.setBoletaComprobante("FFF1-000012");
        ncOrder.setBoletaClienteDni("20123456789");
        ncOrder.setBoletaClienteNombre("Empresa Demo SAC");
        ncOrder.setNcSerie("FFF1");
        ncOrder.setNcNumero(3);
        ncOrder.setNcComprobante("FFF1-000003");
        ncOrder.setNcMotivo("Cancelaci\u00f3n de pedido");
        ncOrder.setNcPdfUrl("https://eco-pizza.test/nc.pdf");
        ncOrder.setNcEmitidaAt(LocalDateTime.now());

        when(orderReadPort.findCompleteOrderById(305)).thenReturn(Optional.of(ncOrder));

        assertTrue(emailService.sendNotaCreditoEmailForOrder(305));

        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender, times(1)).send(captor.capture());

        MimeMessage ncMsg = captor.getValue();
        assertTrue(ncMsg.getSubject().contains("FFF1-000003"));
        assertTrue(ncMsg.getSubject().contains("Factura FFF1-000012"));
        String ncHtml = extractHtml(ncMsg);
        assertSeriousMonochromeHtml(ncHtml);
        assertTrue(ncHtml.contains("Resumen de anulaci\u00f3n SUNAT"));
        assertTrue(ncHtml.contains("Descargar Nota de Cr\u00e9dito (PDF)"));
    }

    private OrderCompleteDTO baseOrderDto(int orderId) {
        OrderCompleteDTO dto = new OrderCompleteDTO();
        dto.setId(orderId);
        dto.setUserId(7);
        dto.setUserName("Carlos Cliente");
        dto.setUserEmail("carlos.cliente@gmail.com");
        dto.setUserPhone("999888777");
        dto.setAddressId(3);
        dto.setAddressLine1("Av. Arequipa 1234");
        dto.setAddressCity("Lima");
        dto.setAddressDistrict("Miraflores");
        dto.setAddressReference("Frente al parque");
        dto.setDeliveryType("DELIVERY");
        dto.setStatus("PENDING");
        dto.setPaymentMethodId(1);
        dto.setPaymentMethodName("Yape");
        dto.setSubtotal(new BigDecimal("45.00"));
        dto.setDeliveryFee(new BigDecimal("5.00"));
        dto.setDiscount(BigDecimal.ZERO);
        dto.setTotal(new BigDecimal("50.00"));
        dto.setCreatedAt(LocalDateTime.now());
        dto.setItems(List.of());
        return dto;
    }

    private String extractHtml(MimeMessage message) throws Exception {
        Object content = message.getContent();
        if (content instanceof Multipart multipart && multipart.getCount() > 0) {
            return multipart.getBodyPart(0).getContent().toString();
        }
        return content != null ? content.toString() : "";
    }

    private void assertSeriousMonochromeHtml(String html) {
        assertNotNull(html);
        String lower = html.toLowerCase();
        assertTrue(html.contains("Eco Pizza"));
        assertTrue(html.contains("DM Sans"));
        assertTrue(html.contains("role=\"presentation\""));
        assertFalse(lower.contains("pizza hut"));
        List<String> forbidden = List.of(
                "#d9251b", "#039340", "#991b1b", "#b45309", "#16a34a",
                "#fca5a5", "#fee2e2", "#fef2f2", "#f0fdf4", "#fffbeb",
                "#fff8f8", "#fff5f6", "#fde68a", "#bbf7d0", "#fecaca",
                "linear-gradient", "font-family:monospace", "<code>");
        for (String token : forbidden) {
            assertFalse(lower.contains(token), "HTML no debe contener color/estilo heredado: " + token);
        }
    }
}
