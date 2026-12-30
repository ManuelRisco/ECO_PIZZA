package com.ecopizza.billing.domain.valueobject;

public record ComprobanteCode(String serie, Integer numero) {

    public String formatted() {
        if (serie == null || serie.isBlank() || numero == null) {
            return null;
        }
        return serie.trim() + "-" + String.format("%06d", numero);
    }

    public static String formatOrNull(String serie, Integer numero) {
        return new ComprobanteCode(serie, numero).formatted();
    }
}
