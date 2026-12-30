package com.ecopizza.billing.domain.valueobject;

import java.util.Locale;

public record BillingSeriesConfig(
        String boletaSerie,
        String facturaSerie,
        String creditNoteSerie
) {
    public static final String DEFAULT_BOLETA_SERIE = "BBB1";
    public static final String DEFAULT_FACTURA_SERIE = "FFF1";
    public static final String DEFAULT_NC_SERIE = "FFF1";

    public BillingSeriesConfig {
        boletaSerie = normalize(boletaSerie, DEFAULT_BOLETA_SERIE);
        facturaSerie = normalize(facturaSerie, DEFAULT_FACTURA_SERIE);
        creditNoteSerie = normalize(creditNoteSerie, DEFAULT_NC_SERIE);
    }

    public static BillingSeriesConfig defaults() {
        return new BillingSeriesConfig(DEFAULT_BOLETA_SERIE, DEFAULT_FACTURA_SERIE, DEFAULT_NC_SERIE);
    }

    private static String normalize(String raw, String fallback) {
        return (raw == null || raw.isBlank()) ? fallback : raw.trim().toUpperCase(Locale.ROOT);
    }
}
