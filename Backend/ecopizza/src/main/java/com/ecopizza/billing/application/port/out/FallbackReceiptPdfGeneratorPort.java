package com.ecopizza.billing.application.port.out;

import com.ecopizza.ordering.domain.model.Order;

public interface FallbackReceiptPdfGeneratorPort {

    byte[] generateReceiptPdf(Order order);

    byte[] generateCreditNotePdf(Order order);
}
