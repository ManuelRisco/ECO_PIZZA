package com.ecopizza.billing.application.usecase.receipt;

import com.ecopizza.billing.application.dto.BoletaEmisionDTO;
import com.ecopizza.billing.application.port.in.IdentityDocumentLookupUseCase;
import com.ecopizza.billing.application.port.out.BillingCustomerPort;
import com.ecopizza.billing.application.port.out.BillingOrderPort;
import com.ecopizza.billing.application.port.out.BillingSequencePort;
import com.ecopizza.billing.application.port.out.ElectronicBillingProviderPort;
import com.ecopizza.billing.application.usecase.CustomerBillingDataResolver;
import com.ecopizza.billing.application.usecase.ReceiptDtoAssembler;
import com.ecopizza.billing.application.usecase.TaxItemCalculator;
import com.ecopizza.billing.application.usecase.pdf.ReceiptPdfMemoryCache;
import com.ecopizza.billing.domain.model.NubefactSubmissionResult;
import com.ecopizza.billing.domain.valueobject.BillingSeriesConfig;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.ordering.application.dto.OrderCompleteDTO;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.shared.domain.port.out.CachePort;
import com.ecopizza.shared.domain.port.out.TransactionPort;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.exception.ResourceNotFoundException;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class EmitElectronicReceiptUseCase {

    private static final DateTimeFormatter NUBEFACT_DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final BillingOrderPort orderPort;
    private final BillingCustomerPort customerPort;
    private final IdentityDocumentLookupUseCase identityLookup;
    private final ElectronicBillingProviderPort billingProvider;
    private final BillingSequencePort billingSequencePort;
    private final TransactionPort transactionPort;
    private final CachePort cachePort;
    private final ReceiptPdfMemoryCache pdfMemoryCache;
    private final BillingSeriesConfig seriesConfig;

    public EmitElectronicReceiptUseCase(BillingOrderPort orderPort,
                                        BillingCustomerPort customerPort,
                                        IdentityDocumentLookupUseCase identityLookup,
                                        ElectronicBillingProviderPort billingProvider,
                                        BillingSequencePort billingSequencePort,
                                        TransactionPort transactionPort,
                                        CachePort cachePort,
                                        ReceiptPdfMemoryCache pdfMemoryCache,
                                        BillingSeriesConfig seriesConfig) {
        this.orderPort = orderPort;
        this.customerPort = customerPort;
        this.identityLookup = identityLookup;
        this.billingProvider = billingProvider;
        this.billingSequencePort = billingSequencePort;
        this.transactionPort = transactionPort;
        this.cachePort = cachePort;
        this.pdfMemoryCache = pdfMemoryCache;
        this.seriesConfig = seriesConfig != null ? seriesConfig : BillingSeriesConfig.defaults();
    }

    public BoletaEmisionDTO emitirBoletaParaPedido(Integer orderId, String requestedDni, String requestedNombre) {
        return emitirComprobanteParaPedido(orderId, null, requestedDni, requestedNombre, null, null);
    }

    public BoletaEmisionDTO emitirComprobanteParaPedido(Integer orderId,
                                                        Integer requestedTipoComprobante,
                                                        String requestedDocumento,
                                                        String requestedNombre,
                                                        String requestedDireccion,
                                                        Boolean rucVerified) {
        if (orderId == null) {
            throw new BadRequestException("El ID del pedido es obligatorio.");
        }
        BoletaEmisionDTO result = transactionPort.executeInTransaction(() -> {
            Order order = orderPort.findOrderById(orderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Pedido #" + orderId + " no encontrado."));

            if (order.getStatus() == Order.OrderStatus.CANCELLED) {
                throw new BadRequestException("No se puede emitir un comprobante electr\u00f3nico para un pedido anulado.");
            }

            if (order.getReceipt().isIssued()
                    && order.getBoletaPdfUrl() != null
                    && !order.getBoletaPdfUrl().isBlank()) {
                return ReceiptDtoAssembler.buildBoletaResultFromOrder(order, seriesConfig);
            }

            Usuario usuario = (order.getUserId() != null && customerPort != null)
                    ? customerPort.findCustomerById(order.getUserId().longValue()).orElse(null)
                    : null;

            int resolvedTipo = CustomerBillingDataResolver.resolveTipoComprobante(requestedTipoComprobante, order, requestedDocumento);
            boolean isFactura = (resolvedTipo == TaxItemCalculator.TIPO_COMPROBANTE_FACTURA);
            String resolvedSerie = isFactura ? seriesConfig.facturaSerie() : seriesConfig.boletaSerie();

            CustomerBillingDataResolver.ResolvedCustomerBillingData customerData =
                    CustomerBillingDataResolver.resolveAndPersistCustomerBillingData(
                            order, usuario, isFactura, requestedDocumento, requestedNombre, requestedDireccion,
                            rucVerified, false, customerPort, identityLookup);

            List<OrderCompleteDTO.OrderItemCompleteDTO> orderItems = billingSequencePort.loadOrderItemsForReceipt(orderId);
            if (orderItems.isEmpty()) {
                throw new BadRequestException("El pedido #" + orderId + " no contiene productos para facturar.");
            }

            TaxItemCalculator.BuiltTaxItems builtItems = TaxItemCalculator.buildNubefactTaxItems(order, orderItems, null);
            String fechaEmision = ZonedDateTime.now(ZoneId.of("America/Lima")).format(NUBEFACT_DATE_FMT);
            int nextNumero = isFactura
                    ? billingSequencePort.determineNextFacturaNumero(resolvedSerie)
                    : billingSequencePort.determineNextBoletaNumero();

            order.getReceipt().prepareForEmission(
                    resolvedTipo,
                    resolvedSerie,
                    customerData.doc(),
                    customerData.nombre(),
                    customerData.direccion(),
                    builtItems.totalGravada(),
                    builtItems.totalIgv());

            NubefactSubmissionResult submission = billingProvider.isConfigured()
                    ? billingProvider.emitDocument(
                            resolvedTipo,
                            resolvedSerie,
                            nextNumero,
                            isFactura ? "6" : "1",
                            customerData.doc(),
                            customerData.nombre(),
                            customerData.direccion(),
                            fechaEmision,
                            builtItems.totalGravada(),
                            builtItems.totalIgv(),
                            builtItems.finalTotal(),
                            builtItems.items(),
                            orderId)
                    : new NubefactSubmissionResult(false, resolvedSerie, nextNumero, null, null, null, null, null, null, null);

            order.getReceipt().recordEmission(orderId, submission, LocalDateTime.now());
            Order saved = orderPort.saveOrder(order);
            if (pdfMemoryCache != null) {
                pdfMemoryCache.evictReceiptPdf(orderId);
            }
            return ReceiptDtoAssembler.buildBoletaResultFromOrder(saved, seriesConfig);
        });
        if (cachePort != null) {
            cachePort.evictAll("users");
        }
        return result;
    }

    public void registrarSolicitudBoletaPendiente(Integer orderId, String requestedDni, String requestedNombre) {
        registrarSolicitudComprobantePendiente(orderId, null, requestedDni, requestedNombre, null, null);
    }

    public void registrarSolicitudComprobantePendiente(Integer orderId,
                                                       Integer requestedTipoComprobante,
                                                       String requestedDocumento,
                                                       String requestedNombre,
                                                       String requestedDireccion,
                                                       Boolean rucVerified) {
        if (orderId == null) {
            throw new BadRequestException("El ID del pedido es obligatorio.");
        }
        transactionPort.executeInTransactionVoid(() -> {
            Order order = orderPort.findOrderById(orderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Pedido #" + orderId + " no encontrado."));

            if (order.getStatus() == Order.OrderStatus.CANCELLED) {
                throw new BadRequestException("No se puede solicitar comprobante para un pedido anulado.");
            }
            if (order.getReceipt().isIssued()) {
                return;
            }

            Usuario usuario = (order.getUserId() != null && customerPort != null)
                    ? customerPort.findCustomerById(order.getUserId().longValue()).orElse(null)
                    : null;

            int resolvedTipo = CustomerBillingDataResolver.resolveTipoComprobante(requestedTipoComprobante, order, requestedDocumento);
            boolean isFactura = (resolvedTipo == TaxItemCalculator.TIPO_COMPROBANTE_FACTURA);
            String resolvedSerie = isFactura ? seriesConfig.facturaSerie() : seriesConfig.boletaSerie();

            CustomerBillingDataResolver.ResolvedCustomerBillingData customerData =
                    CustomerBillingDataResolver.resolveAndPersistCustomerBillingData(
                            order, usuario, isFactura, requestedDocumento, requestedNombre, requestedDireccion,
                            rucVerified, true, customerPort, identityLookup);

            order.getReceipt().markPendingRequest(
                    resolvedTipo,
                    resolvedSerie,
                    customerData.doc(),
                    customerData.nombre(),
                    customerData.direccion());
            orderPort.saveOrder(order);
        });
        if (cachePort != null) {
            cachePort.evictAll("users");
        }
    }
}
