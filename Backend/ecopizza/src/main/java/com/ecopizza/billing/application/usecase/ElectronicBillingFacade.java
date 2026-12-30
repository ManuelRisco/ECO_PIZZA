package com.ecopizza.billing.application.usecase;

import com.ecopizza.billing.application.dto.BoletaEmisionDTO;
import com.ecopizza.billing.application.dto.NotaCreditoEmisionDTO;
import com.ecopizza.billing.application.port.in.ElectronicBillingUseCase;
import com.ecopizza.billing.application.usecase.creditnote.EmitCreditNoteUseCase;
import com.ecopizza.billing.application.usecase.pdf.DownloadReceiptPdfUseCase;
import com.ecopizza.billing.application.usecase.receipt.EmitElectronicReceiptUseCase;

public class ElectronicBillingFacade implements ElectronicBillingUseCase {

    private final EmitElectronicReceiptUseCase emitReceiptUseCase;
    private final EmitCreditNoteUseCase emitCreditNoteUseCase;
    private final DownloadReceiptPdfUseCase downloadPdfUseCase;

    public ElectronicBillingFacade(EmitElectronicReceiptUseCase emitReceiptUseCase,
                                   EmitCreditNoteUseCase emitCreditNoteUseCase,
                                   DownloadReceiptPdfUseCase downloadPdfUseCase) {
        this.emitReceiptUseCase = emitReceiptUseCase;
        this.emitCreditNoteUseCase = emitCreditNoteUseCase;
        this.downloadPdfUseCase = downloadPdfUseCase;
    }

    @Override
    public BoletaEmisionDTO emitirBoletaParaPedido(Integer orderId, String requestedDni, String requestedNombre) {
        return emitReceiptUseCase.emitirBoletaParaPedido(orderId, requestedDni, requestedNombre);
    }

    @Override
    public BoletaEmisionDTO emitirComprobanteParaPedido(Integer orderId,
                                                        Integer requestedTipoComprobante,
                                                        String requestedDocumento,
                                                        String requestedNombre,
                                                        String requestedDireccion,
                                                        Boolean rucVerified) {
        return emitReceiptUseCase.emitirComprobanteParaPedido(
                orderId, requestedTipoComprobante, requestedDocumento, requestedNombre, requestedDireccion, rucVerified);
    }

    @Override
    public void registrarSolicitudBoletaPendiente(Integer orderId, String requestedDni, String requestedNombre) {
        emitReceiptUseCase.registrarSolicitudBoletaPendiente(orderId, requestedDni, requestedNombre);
    }

    @Override
    public void registrarSolicitudComprobantePendiente(Integer orderId,
                                                       Integer requestedTipoComprobante,
                                                       String requestedDocumento,
                                                       String requestedNombre,
                                                       String requestedDireccion,
                                                       Boolean rucVerified) {
        emitReceiptUseCase.registrarSolicitudComprobantePendiente(
                orderId, requestedTipoComprobante, requestedDocumento, requestedNombre, requestedDireccion, rucVerified);
    }

    @Override
    public byte[] obtenerPdfBoleta(Integer orderId) {
        return downloadPdfUseCase.obtenerPdfBoleta(orderId);
    }

    @Override
    public NotaCreditoEmisionDTO emitirNotaCreditoParaPedido(Integer orderId, String motivo) {
        return emitCreditNoteUseCase.emitirNotaCreditoParaPedido(orderId, motivo);
    }

    @Override
    public byte[] obtenerPdfNotaCredito(Integer orderId) {
        return downloadPdfUseCase.obtenerPdfNotaCredito(orderId);
    }
}
