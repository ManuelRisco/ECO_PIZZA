package com.ecopizza.billing.application.usecase.creditnote;

import com.ecopizza.billing.application.dto.NotaCreditoEmisionDTO;
import com.ecopizza.billing.application.port.out.BillingOrderPort;
import com.ecopizza.billing.application.port.out.BillingSequencePort;
import com.ecopizza.billing.application.port.out.ElectronicBillingProviderPort;
import com.ecopizza.billing.application.usecase.ReceiptDtoAssembler;
import com.ecopizza.billing.application.usecase.TaxItemCalculator;
import com.ecopizza.billing.application.usecase.pdf.ReceiptPdfMemoryCache;
import com.ecopizza.billing.domain.model.NubefactSubmissionResult;
import com.ecopizza.billing.domain.valueobject.BillingSeriesConfig;
import com.ecopizza.ordering.application.dto.OrderCompleteDTO;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.ResourceNotFoundException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class EmitCreditNoteUseCase {

    private static final DateTimeFormatter NUBEFACT_DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final BillingOrderPort orderPort;
    private final ElectronicBillingProviderPort billingProvider;
    private final BillingSequencePort billingSequencePort;
    private final TransactionPort transactionPort;
    private final ReceiptPdfMemoryCache pdfMemoryCache;
    private final BillingSeriesConfig seriesConfig;

    public EmitCreditNoteUseCase(BillingOrderPort orderPort,
                                 ElectronicBillingProviderPort billingProvider,
                                 BillingSequencePort billingSequencePort,
                                 TransactionPort transactionPort,
                                 ReceiptPdfMemoryCache pdfMemoryCache,
                                 BillingSeriesConfig seriesConfig) {
        this.orderPort = orderPort;
        this.billingProvider = billingProvider;
        this.billingSequencePort = billingSequencePort;
        this.transactionPort = transactionPort;
        this.pdfMemoryCache = pdfMemoryCache;
        this.seriesConfig = seriesConfig != null ? seriesConfig : BillingSeriesConfig.defaults();
    }

    public NotaCreditoEmisionDTO emitirNotaCreditoParaPedido(Integer orderId, String motivo) {
        if (orderId == null) {
            throw new BadRequestException("El ID del pedido es obligatorio.");
        }
        return transactionPort.executeInTransaction(() -> {
            Order order = orderPort.findOrderById(orderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Pedido #" + orderId + " no encontrado."));

            if (order.getCreditNote().isIssued()) {
                return ReceiptDtoAssembler.buildNotaCreditoResultFromOrder(order, seriesConfig);
            }

            if (order.getBoletaNumero() == null || order.getBoletaSerie() == null || order.getBoletaSerie().isBlank()) {
                throw new BadRequestException("El pedido #" + orderId + " no tiene una Boleta Electr\u00f3nica emitida para anular con Nota de Cr\u00e9dito.");
            }

            String boletaSerie = order.getBoletaSerie().trim();
            int boletaNumero = order.getBoletaNumero();
            boolean isFacturaModificada = order.getReceipt().isFactura();
            String boletaComprobante = boletaSerie + "-" + String.format("%06d", boletaNumero);
            String cleanMotivo = (motivo != null && !motivo.isBlank())
                    ? motivo.trim()
                    : ("Anulaci\u00f3n de la operaci\u00f3n - Pedido #" + orderId + " ("
                        + (isFacturaModificada ? "Factura " : "Boleta ") + boletaComprobante + ")");
            if (cleanMotivo.length() > 250) {
                cleanMotivo = cleanMotivo.substring(0, 250);
            }

            String cleanDni = order.getBoletaClienteDni() != null && !order.getBoletaClienteDni().isBlank()
                    ? order.getBoletaClienteDni().trim()
                    : (isFacturaModificada ? "00000000000" : "00000000");
            String cleanNombre = order.getBoletaClienteNombre() != null && !order.getBoletaClienteNombre().isBlank()
                    ? order.getBoletaClienteNombre().trim().toUpperCase(Locale.ROOT)
                    : ((isFacturaModificada ? "EMPRESA RUC " : "CLIENTE DNI ") + cleanDni);
            String cleanDireccion = order.getBoletaClienteDireccion() != null && !order.getBoletaClienteDireccion().isBlank()
                    ? order.getBoletaClienteDireccion().trim().toUpperCase(Locale.ROOT)
                    : "LIMA";

            List<OrderCompleteDTO.OrderItemCompleteDTO> orderItems = billingSequencePort.loadOrderItemsForReceipt(orderId);
            TaxItemCalculator.BuiltTaxItems builtItems =
                    TaxItemCalculator.buildNubefactTaxItems(order, orderItems, "ANULACION PEDIDO #" + orderId);
            String fechaEmision = ZonedDateTime.now(ZoneId.of("America/Lima")).format(NUBEFACT_DATE_FMT);

            String primarySerie = isFacturaModificada
                    ? seriesConfig.creditNoteSerie()
                    : boletaSerie.toUpperCase(Locale.ROOT);
            List<String> seriesToTry = List.of(primarySerie);

            NubefactSubmissionResult submission = billingProvider.isConfigured()
                    ? billingProvider.emitCreditNote(
                            seriesToTry,
                            billingSequencePort::determineNextNotaCreditoNumero,
                            isFacturaModificada,
                            boletaSerie,
                            boletaNumero,
                            cleanDni,
                            cleanNombre,
                            cleanDireccion,
                            fechaEmision,
                            builtItems.totalGravada(),
                            builtItems.totalIgv(),
                            builtItems.finalTotal(),
                            cleanMotivo,
                            builtItems.items(),
                            orderId)
                    : new NubefactSubmissionResult(
                            false,
                            primarySerie,
                            billingSequencePort.determineNextNotaCreditoNumero(primarySerie),
                            null, null, null, null, null, null, null);

            order.getCreditNote().recordEmission(
                    orderId,
                    TaxItemCalculator.TIPO_NC_ANULACION_OPERACION,
                    cleanMotivo,
                    submission,
                    LocalDateTime.now());
            order.setBoletaEstado("ANULADA_NC");

            Order saved = orderPort.saveOrder(order);
            if (pdfMemoryCache != null) {
                pdfMemoryCache.evictCreditNotePdf(orderId);
            }
            return ReceiptDtoAssembler.buildNotaCreditoResultFromOrder(saved, seriesConfig);
        });
    }
}
