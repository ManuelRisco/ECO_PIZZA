package com.ecopizza.billing.domain;

import com.ecopizza.billing.domain.model.CreditNoteInfo;
import com.ecopizza.billing.domain.model.ElectronicReceiptInfo;
import com.ecopizza.billing.domain.model.NubefactSubmissionResult;
import com.ecopizza.billing.domain.valueobject.BillingSeriesConfig;
import com.ecopizza.billing.domain.valueobject.ComprobanteCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Billing Domain - Pruebas puras de comprobantes y value objects")
class BillingDomainTest {

    @Test
    @DisplayName("ComprobanteCode y BillingSeriesConfig formatean series correctamente")
    void comprobanteAndSeriesValueObjects() {
        assertEquals("BBB1-000015", new ComprobanteCode("BBB1", 15).formatted());
        assertEquals("FFF1-000003", ComprobanteCode.formatOrNull("FFF1", 3));
        assertNull(ComprobanteCode.formatOrNull(null, 5));

        BillingSeriesConfig defaults = BillingSeriesConfig.defaults();
        assertEquals("BBB1", defaults.boletaSerie());
        assertEquals("FFF1", defaults.facturaSerie());
        assertEquals("FFF1", defaults.creditNoteSerie());

        BillingSeriesConfig normalized = new BillingSeriesConfig(" b001 ", " f001 ", "");
        assertEquals("B001", normalized.boletaSerie());
        assertEquals("F001", normalized.facturaSerie());
        assertEquals("FFF1", normalized.creditNoteSerie());
    }

    @Test
    @DisplayName("ElectronicReceiptInfo gestiona solicitud pendiente, emisi\u00f3n y anulaci\u00f3n sin emisi\u00f3n")
    void electronicReceiptLifecycle() {
        ElectronicReceiptInfo receipt = new ElectronicReceiptInfo();
        receipt.markPendingRequest(1, "FFF1", "20538225763", "ECOPIZZA SAC", "LIMA");
        assertTrue(receipt.isFactura());
        assertFalse(receipt.isIssued());
        assertEquals("PENDIENTE_ENTREGA", receipt.getBoletaEstado());

        receipt.markCancelledWithoutEmission();
        assertEquals("ANULADA_SIN_EMISION", receipt.getBoletaEstado());

        receipt.prepareForEmission(1, "FFF1", "20538225763", "ECOPIZZA SAC", "LIMA",
                new BigDecimal("84.75"), new BigDecimal("15.25"));
        NubefactSubmissionResult submission = new NubefactSubmissionResult(
                true, "FFF1", 9,
                "https://nubefact.test/pdf", "https://nubefact.test/xml",
                "https://nubefact.test/cdr", "https://nubefact.test/enlace",
                "hash123", "qr123", null);
        receipt.recordEmission(300, submission, LocalDateTime.now());

        assertTrue(receipt.isIssued());
        assertEquals("FFF1-000009", receipt.getFormattedComprobante());
        assertEquals("EMITIDA", receipt.getBoletaEstado());
        assertNull(receipt.getBoletaError());
    }

    @Test
    @DisplayName("CreditNoteInfo registra emisi\u00f3n y formatea comprobante NC")
    void creditNoteLifecycle() {
        CreditNoteInfo nc = new CreditNoteInfo();
        assertFalse(nc.isIssued());

        NubefactSubmissionResult submission = new NubefactSubmissionResult(
                true, "FFF1", 4,
                "https://nubefact.test/nc.pdf", null, null, null, "nchash", "ncqr", null);
        nc.recordEmission(300, 1, "Anulaci\u00f3n por cliente", submission, LocalDateTime.now());

        assertTrue(nc.isIssued());
        assertEquals("FFF1-000004", nc.getFormattedComprobante());
        assertEquals("EMITIDA", nc.getNcEstado());
    }
}
