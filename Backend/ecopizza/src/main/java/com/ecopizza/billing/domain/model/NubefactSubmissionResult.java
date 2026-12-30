package com.ecopizza.billing.domain.model;

public record NubefactSubmissionResult(
        boolean succeeded,
        String usedSerie,
        int usedNumero,
        String pdfUrl,
        String xmlUrl,
        String cdrUrl,
        String enlace,
        String hash,
        String qr,
        String errorMessage
) {
}
