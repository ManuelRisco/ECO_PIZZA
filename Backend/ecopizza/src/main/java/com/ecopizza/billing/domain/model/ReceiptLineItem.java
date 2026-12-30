package com.ecopizza.billing.domain.model;

import java.math.BigDecimal;

public record ReceiptLineItem(
        String unidadMedida,
        String codigo,
        String descripcion,
        int cantidad,
        BigDecimal rawLineTotal
) {
}
