package com.ecopizza.billing.domain.model;

import com.ecopizza.billing.domain.valueobject.ComprobanteCode;

import java.time.LocalDateTime;
import java.util.Optional;

public class CreditNoteInfo {

    private String ncSerie;
    private Integer ncNumero;
    private Integer ncTipoNota;
    private String ncMotivo;
    private String ncPdfUrl;
    private String ncXmlUrl;
    private String ncCdrUrl;
    private String ncEnlace;
    private String ncHash;
    private String ncQr;
    private String ncEstado;
    private String ncError;
    private LocalDateTime ncEmitidaAt;

    public CreditNoteInfo() {
    }

    public CreditNoteInfo(String ncSerie, Integer ncNumero, Integer ncTipoNota, String ncMotivo,
                          String ncPdfUrl, String ncXmlUrl, String ncCdrUrl, String ncEnlace,
                          String ncHash, String ncQr, String ncEstado, String ncError,
                          LocalDateTime ncEmitidaAt) {
        this.ncSerie = ncSerie;
        this.ncNumero = ncNumero;
        this.ncTipoNota = ncTipoNota;
        this.ncMotivo = ncMotivo;
        this.ncPdfUrl = ncPdfUrl;
        this.ncXmlUrl = ncXmlUrl;
        this.ncCdrUrl = ncCdrUrl;
        this.ncEnlace = ncEnlace;
        this.ncHash = ncHash;
        this.ncQr = ncQr;
        this.ncEstado = ncEstado;
        this.ncError = ncError;
        this.ncEmitidaAt = ncEmitidaAt;
    }

    public Optional<ComprobanteCode> comprobanteCode() {
        if (ncSerie != null && !ncSerie.isBlank() && ncNumero != null) {
            return Optional.of(new ComprobanteCode(ncSerie, ncNumero));
        }
        return Optional.empty();
    }

    public String getFormattedComprobante() {
        return comprobanteCode().map(ComprobanteCode::formatted).orElse(null);
    }

    public boolean isIssued() {
        return "EMITIDA".equalsIgnoreCase(ncEstado)
                && ncSerie != null
                && ncNumero != null;
    }

    public void recordEmission(Integer orderId, int tipoNota, String motivo,
                               NubefactSubmissionResult submission, LocalDateTime emittedAt) {
        this.ncSerie = submission.usedSerie();
        this.ncNumero = submission.usedNumero();
        this.ncTipoNota = tipoNota;
        this.ncMotivo = motivo;
        this.ncEmitidaAt = emittedAt;
        if (submission.succeeded()) {
            this.ncPdfUrl = submission.pdfUrl();
            this.ncXmlUrl = submission.xmlUrl();
            this.ncCdrUrl = submission.cdrUrl();
            this.ncEnlace = submission.enlace();
            this.ncHash = submission.hash();
            this.ncQr = submission.qr();
            this.ncEstado = "EMITIDA";
            this.ncError = null;
        } else {
            recordFallbackFailure(orderId, submission.errorMessage());
        }
    }

    public void recordFallbackFailure(Integer orderId, String errorMessage) {
        this.ncPdfUrl = "/api/sunat/nota-credito/order/" + orderId + "/pdf";
        this.ncEstado = "EMITIDA";
        this.ncError = errorMessage != null && errorMessage.length() > 480
                ? errorMessage.substring(0, 480)
                : errorMessage;
    }

    public void mergeNonNullFrom(CreditNoteInfo src) {
        if (src == null) return;
        if (src.getNcSerie() != null) this.ncSerie = src.getNcSerie();
        if (src.getNcNumero() != null) this.ncNumero = src.getNcNumero();
        if (src.getNcTipoNota() != null) this.ncTipoNota = src.getNcTipoNota();
        if (src.getNcMotivo() != null) this.ncMotivo = src.getNcMotivo();
        if (src.getNcPdfUrl() != null) this.ncPdfUrl = src.getNcPdfUrl();
        if (src.getNcXmlUrl() != null) this.ncXmlUrl = src.getNcXmlUrl();
        if (src.getNcCdrUrl() != null) this.ncCdrUrl = src.getNcCdrUrl();
        if (src.getNcEnlace() != null) this.ncEnlace = src.getNcEnlace();
        if (src.getNcHash() != null) this.ncHash = src.getNcHash();
        if (src.getNcQr() != null) this.ncQr = src.getNcQr();
        if (src.getNcEstado() != null) this.ncEstado = src.getNcEstado();
        if (src.getNcError() != null) this.ncError = src.getNcError();
        if (src.getNcEmitidaAt() != null) this.ncEmitidaAt = src.getNcEmitidaAt();
    }

    public String getNcSerie() { return ncSerie; }
    public void setNcSerie(String ncSerie) { this.ncSerie = ncSerie; }
    public Integer getNcNumero() { return ncNumero; }
    public void setNcNumero(Integer ncNumero) { this.ncNumero = ncNumero; }
    public Integer getNcTipoNota() { return ncTipoNota; }
    public void setNcTipoNota(Integer ncTipoNota) { this.ncTipoNota = ncTipoNota; }
    public String getNcMotivo() { return ncMotivo; }
    public void setNcMotivo(String ncMotivo) { this.ncMotivo = ncMotivo; }
    public String getNcPdfUrl() { return ncPdfUrl; }
    public void setNcPdfUrl(String ncPdfUrl) { this.ncPdfUrl = ncPdfUrl; }
    public String getNcXmlUrl() { return ncXmlUrl; }
    public void setNcXmlUrl(String ncXmlUrl) { this.ncXmlUrl = ncXmlUrl; }
    public String getNcCdrUrl() { return ncCdrUrl; }
    public void setNcCdrUrl(String ncCdrUrl) { this.ncCdrUrl = ncCdrUrl; }
    public String getNcEnlace() { return ncEnlace; }
    public void setNcEnlace(String ncEnlace) { this.ncEnlace = ncEnlace; }
    public String getNcHash() { return ncHash; }
    public void setNcHash(String ncHash) { this.ncHash = ncHash; }
    public String getNcQr() { return ncQr; }
    public void setNcQr(String ncQr) { this.ncQr = ncQr; }
    public String getNcEstado() { return ncEstado; }
    public void setNcEstado(String ncEstado) { this.ncEstado = ncEstado; }
    public String getNcError() { return ncError; }
    public void setNcError(String ncError) { this.ncError = ncError; }
    public LocalDateTime getNcEmitidaAt() { return ncEmitidaAt; }
    public void setNcEmitidaAt(LocalDateTime ncEmitidaAt) { this.ncEmitidaAt = ncEmitidaAt; }
}
