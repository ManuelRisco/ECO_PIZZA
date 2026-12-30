package com.ecopizza.billing.domain.model;

import com.ecopizza.billing.domain.valueobject.ComprobanteCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;

public class ElectronicReceiptInfo {

    private Boolean wantsBoleta = false;
    private Integer boletaTipoComprobante;
    private String boletaSerie;
    private Integer boletaNumero;
    private String boletaClienteDni;
    private String boletaClienteNombre;
    private String boletaClienteDireccion;
    private String boletaPdfUrl;
    private String boletaXmlUrl;
    private String boletaCdrUrl;
    private String boletaEnlace;
    private String boletaHash;
    private String boletaQr;
    private String boletaEstado;
    private String boletaError;
    private BigDecimal boletaTotalGravada;
    private BigDecimal boletaTotalIgv;
    private LocalDateTime boletaEmitidaAt;

    public ElectronicReceiptInfo() {
    }

    public ElectronicReceiptInfo(Boolean wantsBoleta, Integer boletaTipoComprobante, String boletaSerie,
                                 Integer boletaNumero, String boletaClienteDni, String boletaClienteNombre,
                                 String boletaClienteDireccion, String boletaPdfUrl, String boletaXmlUrl,
                                 String boletaCdrUrl, String boletaEnlace, String boletaHash, String boletaQr,
                                 String boletaEstado, String boletaError, BigDecimal boletaTotalGravada,
                                 BigDecimal boletaTotalIgv, LocalDateTime boletaEmitidaAt) {
        this.wantsBoleta = wantsBoleta;
        this.boletaTipoComprobante = boletaTipoComprobante;
        this.boletaSerie = boletaSerie;
        this.boletaNumero = boletaNumero;
        this.boletaClienteDni = boletaClienteDni;
        this.boletaClienteNombre = boletaClienteNombre;
        this.boletaClienteDireccion = boletaClienteDireccion;
        this.boletaPdfUrl = boletaPdfUrl;
        this.boletaXmlUrl = boletaXmlUrl;
        this.boletaCdrUrl = boletaCdrUrl;
        this.boletaEnlace = boletaEnlace;
        this.boletaHash = boletaHash;
        this.boletaQr = boletaQr;
        this.boletaEstado = boletaEstado;
        this.boletaError = boletaError;
        this.boletaTotalGravada = boletaTotalGravada;
        this.boletaTotalIgv = boletaTotalIgv;
        this.boletaEmitidaAt = boletaEmitidaAt;
    }

    public Optional<ComprobanteCode> comprobanteCode() {
        if (boletaSerie != null && !boletaSerie.isBlank() && boletaNumero != null) {
            return Optional.of(new ComprobanteCode(boletaSerie, boletaNumero));
        }
        return Optional.empty();
    }

    public String getFormattedComprobante() {
        return comprobanteCode().map(ComprobanteCode::formatted).orElse(null);
    }

    public boolean isIssued() {
        return "EMITIDA".equalsIgnoreCase(boletaEstado)
                && boletaSerie != null
                && boletaNumero != null;
    }

    public boolean isFactura() {
        return Integer.valueOf(1).equals(boletaTipoComprobante)
                || (boletaSerie != null && boletaSerie.toUpperCase(Locale.ROOT).startsWith("F"));
    }

    public void ensureDefaults() {
        if (wantsBoleta == null) {
            wantsBoleta = false;
        }
    }

    public void markCancelledWithoutEmission() {
        if (Boolean.TRUE.equals(wantsBoleta) && boletaNumero == null) {
            this.boletaEstado = "ANULADA_SIN_EMISION";
        }
    }

    public void markPendingRequest(int tipoComprobante, String serie, String doc, String nombre, String direccion) {
        this.wantsBoleta = true;
        this.boletaTipoComprobante = tipoComprobante;
        this.boletaSerie = serie;
        this.boletaClienteDni = doc;
        this.boletaClienteNombre = nombre;
        this.boletaClienteDireccion = direccion;
        this.boletaEstado = "PENDIENTE_ENTREGA";
        this.boletaError = null;
    }

    public void prepareForEmission(int tipoComprobante, String serie, String doc, String nombre, String direccion,
                                   BigDecimal totalGravada, BigDecimal totalIgv) {
        this.wantsBoleta = true;
        this.boletaTipoComprobante = tipoComprobante;
        this.boletaSerie = serie;
        this.boletaClienteDni = doc;
        this.boletaClienteNombre = nombre;
        this.boletaClienteDireccion = direccion;
        this.boletaTotalGravada = totalGravada;
        this.boletaTotalIgv = totalIgv;
    }

    public void recordEmission(Integer orderId, NubefactSubmissionResult submission, LocalDateTime emittedAt) {
        this.boletaNumero = submission.usedNumero();
        this.boletaEmitidaAt = emittedAt;
        if (submission.succeeded()) {
            this.boletaPdfUrl = submission.pdfUrl();
            this.boletaXmlUrl = submission.xmlUrl();
            this.boletaCdrUrl = submission.cdrUrl();
            this.boletaEnlace = submission.enlace();
            this.boletaHash = submission.hash();
            this.boletaQr = submission.qr();
            this.boletaEstado = "EMITIDA";
            this.boletaError = null;
        } else {
            recordFallbackFailure(orderId, submission.errorMessage());
        }
    }

    public void recordFallbackFailure(Integer orderId, String errorMessage) {
        this.boletaPdfUrl = "/api/sunat/boleta/order/" + orderId + "/pdf";
        this.boletaEstado = "EMITIDA";
        this.boletaError = errorMessage != null && errorMessage.length() > 480
                ? errorMessage.substring(0, 480)
                : errorMessage;
    }

    public void mergeNonNullFrom(ElectronicReceiptInfo src) {
        if (src == null) return;
        if (src.getWantsBoleta() != null) this.wantsBoleta = src.getWantsBoleta();
        if (src.getBoletaTipoComprobante() != null) this.boletaTipoComprobante = src.getBoletaTipoComprobante();
        if (src.getBoletaSerie() != null) this.boletaSerie = src.getBoletaSerie();
        if (src.getBoletaNumero() != null) this.boletaNumero = src.getBoletaNumero();
        if (src.getBoletaClienteDni() != null) this.boletaClienteDni = src.getBoletaClienteDni();
        if (src.getBoletaClienteNombre() != null) this.boletaClienteNombre = src.getBoletaClienteNombre();
        if (src.getBoletaClienteDireccion() != null) this.boletaClienteDireccion = src.getBoletaClienteDireccion();
        if (src.getBoletaPdfUrl() != null) this.boletaPdfUrl = src.getBoletaPdfUrl();
        if (src.getBoletaXmlUrl() != null) this.boletaXmlUrl = src.getBoletaXmlUrl();
        if (src.getBoletaCdrUrl() != null) this.boletaCdrUrl = src.getBoletaCdrUrl();
        if (src.getBoletaEnlace() != null) this.boletaEnlace = src.getBoletaEnlace();
        if (src.getBoletaHash() != null) this.boletaHash = src.getBoletaHash();
        if (src.getBoletaQr() != null) this.boletaQr = src.getBoletaQr();
        if (src.getBoletaEstado() != null) this.boletaEstado = src.getBoletaEstado();
        if (src.getBoletaError() != null) this.boletaError = src.getBoletaError();
        if (src.getBoletaTotalGravada() != null) this.boletaTotalGravada = src.getBoletaTotalGravada();
        if (src.getBoletaTotalIgv() != null) this.boletaTotalIgv = src.getBoletaTotalIgv();
        if (src.getBoletaEmitidaAt() != null) this.boletaEmitidaAt = src.getBoletaEmitidaAt();
    }

    public Boolean getWantsBoleta() { return wantsBoleta; }
    public void setWantsBoleta(Boolean wantsBoleta) { this.wantsBoleta = wantsBoleta; }
    public Integer getBoletaTipoComprobante() { return boletaTipoComprobante; }
    public void setBoletaTipoComprobante(Integer boletaTipoComprobante) { this.boletaTipoComprobante = boletaTipoComprobante; }
    public String getBoletaSerie() { return boletaSerie; }
    public void setBoletaSerie(String boletaSerie) { this.boletaSerie = boletaSerie; }
    public Integer getBoletaNumero() { return boletaNumero; }
    public void setBoletaNumero(Integer boletaNumero) { this.boletaNumero = boletaNumero; }
    public String getBoletaClienteDni() { return boletaClienteDni; }
    public void setBoletaClienteDni(String boletaClienteDni) { this.boletaClienteDni = boletaClienteDni; }
    public String getBoletaClienteNombre() { return boletaClienteNombre; }
    public void setBoletaClienteNombre(String boletaClienteNombre) { this.boletaClienteNombre = boletaClienteNombre; }
    public String getBoletaClienteDireccion() { return boletaClienteDireccion; }
    public void setBoletaClienteDireccion(String boletaClienteDireccion) { this.boletaClienteDireccion = boletaClienteDireccion; }
    public String getBoletaPdfUrl() { return boletaPdfUrl; }
    public void setBoletaPdfUrl(String boletaPdfUrl) { this.boletaPdfUrl = boletaPdfUrl; }
    public String getBoletaXmlUrl() { return boletaXmlUrl; }
    public void setBoletaXmlUrl(String boletaXmlUrl) { this.boletaXmlUrl = boletaXmlUrl; }
    public String getBoletaCdrUrl() { return boletaCdrUrl; }
    public void setBoletaCdrUrl(String boletaCdrUrl) { this.boletaCdrUrl = boletaCdrUrl; }
    public String getBoletaEnlace() { return boletaEnlace; }
    public void setBoletaEnlace(String boletaEnlace) { this.boletaEnlace = boletaEnlace; }
    public String getBoletaHash() { return boletaHash; }
    public void setBoletaHash(String boletaHash) { this.boletaHash = boletaHash; }
    public String getBoletaQr() { return boletaQr; }
    public void setBoletaQr(String boletaQr) { this.boletaQr = boletaQr; }
    public String getBoletaEstado() { return boletaEstado; }
    public void setBoletaEstado(String boletaEstado) { this.boletaEstado = boletaEstado; }
    public String getBoletaError() { return boletaError; }
    public void setBoletaError(String boletaError) { this.boletaError = boletaError; }
    public BigDecimal getBoletaTotalGravada() { return boletaTotalGravada; }
    public void setBoletaTotalGravada(BigDecimal boletaTotalGravada) { this.boletaTotalGravada = boletaTotalGravada; }
    public BigDecimal getBoletaTotalIgv() { return boletaTotalIgv; }
    public void setBoletaTotalIgv(BigDecimal boletaTotalIgv) { this.boletaTotalIgv = boletaTotalIgv; }
    public LocalDateTime getBoletaEmitidaAt() { return boletaEmitidaAt; }
    public void setBoletaEmitidaAt(LocalDateTime boletaEmitidaAt) { this.boletaEmitidaAt = boletaEmitidaAt; }
}
