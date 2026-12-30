package com.ecopizza.shared.settings.domain.model;

import com.ecopizza.shared.exception.BadRequestException;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class DeliveryFeeSetting {

    public static final String KEY_DELIVERY_FEE = "DELIVERY_FEE";
    public static final BigDecimal DEFAULT_DELIVERY_FEE = new BigDecimal("5.00");
    public static final BigDecimal MAX_DELIVERY_FEE = new BigDecimal("500.00");
    public static final String CURRENCY_PEN = "PEN";

    private DeliveryFeeSetting() {
    }

    public static BigDecimal normalizeAndValidate(BigDecimal rawFee) {
        if (rawFee == null) {
            throw new BadRequestException("El costo de delivery es obligatorio.");
        }
        BigDecimal normalized = rawFee.setScale(2, RoundingMode.HALF_UP);
        if (normalized.compareTo(BigDecimal.ZERO) < 0) {
            throw new BadRequestException("El costo de delivery no puede ser negativo.");
        }
        if (normalized.compareTo(MAX_DELIVERY_FEE) > 0) {
            throw new BadRequestException("El costo de delivery no puede superar S/ 500.00.");
        }
        return normalized;
    }

    public static BigDecimal parseOrDefault(String rawVal) {
        if (rawVal == null || rawVal.isBlank()) {
            return DEFAULT_DELIVERY_FEE;
        }
        try {
            BigDecimal val = new BigDecimal(rawVal.trim()).setScale(2, RoundingMode.HALF_UP);
            return val.compareTo(BigDecimal.ZERO) >= 0 ? val : DEFAULT_DELIVERY_FEE;
        } catch (NumberFormatException ex) {
            return DEFAULT_DELIVERY_FEE;
        }
    }
}
