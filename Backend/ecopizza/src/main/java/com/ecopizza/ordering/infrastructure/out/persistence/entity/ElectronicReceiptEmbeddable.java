package com.ecopizza.ordering.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class ElectronicReceiptEmbeddable {

    @Column(name = "wants_boleta")
    private Boolean wantsBoleta = false;

    @Column(name = "boleta_tipo_comprobante")
    private Integer boletaTipoComprobante;

    @Column(name = "boleta_serie", length = 10)
    private String boletaSerie;

    @Column(name = "boleta_numero")
    private Integer boletaNumero;

    @Column(name = "boleta_cliente_dni", length = 15)
    private String boletaClienteDni;

    @Column(name = "boleta_cliente_nombre", length = 200)
    private String boletaClienteNombre;

    @Column(name = "boleta_cliente_direccion", length = 255)
    private String boletaClienteDireccion;

    @Column(name = "boleta_pdf_url", length = 500)
    private String boletaPdfUrl;

    @Column(name = "boleta_xml_url", length = 500)
    private String boletaXmlUrl;

    @Column(name = "boleta_cdr_url", length = 500)
    private String boletaCdrUrl;

    @Column(name = "boleta_enlace", length = 500)
    private String boletaEnlace;

    @Column(name = "boleta_hash", length = 255)
    private String boletaHash;

    @Column(name = "boleta_qr", length = 500)
    private String boletaQr;

    @Column(name = "boleta_estado", length = 40)
    private String boletaEstado;

    @Column(name = "boleta_error", length = 500)
    private String boletaError;

    @Column(name = "boleta_total_gravada")
    private BigDecimal boletaTotalGravada;

    @Column(name = "boleta_total_igv")
    private BigDecimal boletaTotalIgv;

    @Column(name = "boleta_emitida_at")
    private LocalDateTime boletaEmitidaAt;
}
