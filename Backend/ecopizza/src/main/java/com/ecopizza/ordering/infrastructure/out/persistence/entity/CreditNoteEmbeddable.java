package com.ecopizza.ordering.infrastructure.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
public class CreditNoteEmbeddable {

    @Column(name = "nc_serie", length = 10)
    private String ncSerie;

    @Column(name = "nc_numero")
    private Integer ncNumero;

    @Column(name = "nc_tipo_nota")
    private Integer ncTipoNota;

    @Column(name = "nc_motivo", length = 255)
    private String ncMotivo;

    @Column(name = "nc_pdf_url", length = 500)
    private String ncPdfUrl;

    @Column(name = "nc_xml_url", length = 500)
    private String ncXmlUrl;

    @Column(name = "nc_cdr_url", length = 500)
    private String ncCdrUrl;

    @Column(name = "nc_enlace", length = 500)
    private String ncEnlace;

    @Column(name = "nc_hash", length = 255)
    private String ncHash;

    @Column(name = "nc_qr", length = 500)
    private String ncQr;

    @Column(name = "nc_estado", length = 40)
    private String ncEstado;

    @Column(name = "nc_error", length = 500)
    private String ncError;

    @Column(name = "nc_emitida_at")
    private LocalDateTime ncEmitidaAt;
}
