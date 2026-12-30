package com.ecopizza.billing.application.usecase.pdf;

import com.ecopizza.billing.application.port.out.BillingOrderPort;
import com.ecopizza.billing.application.port.out.ElectronicBillingProviderPort;
import com.ecopizza.billing.application.port.out.FallbackReceiptPdfGeneratorPort;
import com.ecopizza.billing.application.usecase.receipt.EmitElectronicReceiptUseCase;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.ResourceNotFoundException;

import java.util.Optional;

public class DownloadReceiptPdfUseCase {

    private final BillingOrderPort orderPort;
    private final ElectronicBillingProviderPort billingProvider;
    private final FallbackReceiptPdfGeneratorPort fallbackPdfGenerator;
    private final EmitElectronicReceiptUseCase emitReceiptUseCase;
    private final ReceiptPdfMemoryCache pdfMemoryCache;

    public DownloadReceiptPdfUseCase(BillingOrderPort orderPort,
                                     ElectronicBillingProviderPort billingProvider,
                                     FallbackReceiptPdfGeneratorPort fallbackPdfGenerator,
                                     EmitElectronicReceiptUseCase emitReceiptUseCase,
                                     ReceiptPdfMemoryCache pdfMemoryCache) {
        this.orderPort = orderPort;
        this.billingProvider = billingProvider;
        this.fallbackPdfGenerator = fallbackPdfGenerator;
        this.emitReceiptUseCase = emitReceiptUseCase;
        this.pdfMemoryCache = pdfMemoryCache;
    }

    public byte[] obtenerPdfBoleta(Integer orderId) {
        if (orderId == null) {
            throw new BadRequestException("ID de pedido inv\u00e1lido.");
        }
        byte[] cached = pdfMemoryCache.getReceiptPdf(orderId);
        if (cached != null && cached.length > 100) {
            return cached;
        }

        Order order = orderPort.findOrderById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido #" + orderId + " no encontrado."));

        if (order.getBoletaNumero() == null
                && (order.getStatus() == Order.OrderStatus.CANCELLED
                    || "ANULADA_SIN_EMISION".equalsIgnoreCase(order.getBoletaEstado()))) {
            throw new BadRequestException("Este pedido fue anulado y no posee una Boleta Electr\u00f3nica emitida.");
        }
        if ("PENDIENTE_ENTREGA".equalsIgnoreCase(order.getBoletaEstado()) && order.getBoletaNumero() == null) {
            throw new BadRequestException("La Boleta Electr\u00f3nica se emitir\u00e1 autom\u00e1ticamente al confirmar la entrega y el pago en efectivo.");
        }

        if (order.getBoletaNumero() == null || order.getBoletaEstado() == null) {
            emitReceiptUseCase.emitirBoletaParaPedido(orderId, order.getBoletaClienteDni(), order.getBoletaClienteNombre());
            order = orderPort.findOrderById(orderId).orElseThrow();
        }

        Optional<byte[]> remotePdf = billingProvider.downloadRemotePdf(order.getBoletaPdfUrl());
        if (remotePdf.isPresent()) {
            pdfMemoryCache.putReceiptPdf(orderId, remotePdf.get());
            return remotePdf.get();
        }

        byte[] fallbackPdf = fallbackPdfGenerator.generateReceiptPdf(order);
        pdfMemoryCache.putReceiptPdf(orderId, fallbackPdf);
        return fallbackPdf;
    }

    public byte[] obtenerPdfNotaCredito(Integer orderId) {
        if (orderId == null) {
            throw new BadRequestException("ID de pedido inv\u00e1lido.");
        }
        byte[] cached = pdfMemoryCache.getCreditNotePdf(orderId);
        if (cached != null && cached.length > 100) {
            return cached;
        }

        Order order = orderPort.findOrderById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido #" + orderId + " no encontrado."));

        if (order.getNcNumero() == null || order.getNcSerie() == null) {
            throw new BadRequestException("El pedido #" + orderId + " no tiene una Nota de Cr\u00e9dito Electr\u00f3nica emitida.");
        }

        Optional<byte[]> remotePdf = billingProvider.downloadRemotePdf(order.getNcPdfUrl());
        if (remotePdf.isPresent()) {
            pdfMemoryCache.putCreditNotePdf(orderId, remotePdf.get());
            return remotePdf.get();
        }

        byte[] fallbackPdf = fallbackPdfGenerator.generateCreditNotePdf(order);
        pdfMemoryCache.putCreditNotePdf(orderId, fallbackPdf);
        return fallbackPdf;
    }
}
