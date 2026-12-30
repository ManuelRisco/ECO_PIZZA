package com.ecopizza.billing.infrastructure.in.web;

import com.ecopizza.billing.application.dto.BoletaEmisionDTO;
import com.ecopizza.billing.application.dto.ConfigurarDniRequestDTO;
import com.ecopizza.billing.application.dto.ConfigurarRucRequestDTO;
import com.ecopizza.billing.application.dto.DniLookupDTO;
import com.ecopizza.billing.application.dto.EmitirBoletaRequestDTO;
import com.ecopizza.billing.application.dto.EmitirNotaCreditoRequestDTO;
import com.ecopizza.billing.application.dto.NotaCreditoEmisionDTO;
import com.ecopizza.billing.application.dto.RucLookupDTO;
import com.ecopizza.billing.application.port.in.ElectronicBillingUseCase;
import com.ecopizza.billing.application.port.in.IdentityDocumentLookupUseCase;
import com.ecopizza.identity.application.dto.UsuarioDTO;
import com.ecopizza.identity.application.mapper.UsuarioMapper;
import com.ecopizza.identity.domain.model.Usuario;
import com.ecopizza.notifications.application.port.in.OrderNotificationUseCase;
import com.ecopizza.ordering.application.port.in.OrderManagementUseCase;
import com.ecopizza.ordering.domain.model.Order;
import com.ecopizza.payments.application.port.in.PaymentManagementUseCase;
import com.ecopizza.payments.domain.model.Payment;
import com.ecopizza.shared.api.ApiResponse;
import com.ecopizza.shared.exception.BadRequestException;
import com.ecopizza.shared.security.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

@RestController
@RequestMapping("/api/sunat")
public class SunatReniecController {

    private final ElectronicBillingUseCase electronicBillingUseCase;
    private final IdentityDocumentLookupUseCase identityLookupUseCase;
    private final OrderManagementUseCase orderManagementUseCase;
    private final OrderNotificationUseCase orderNotificationUseCase;
    private final SecurityUtils securityUtils;
    private final UsuarioMapper usuarioMapper;
    private PaymentManagementUseCase paymentManagementUseCase;

    @Autowired(required = false)
    public void setPaymentManagementUseCase(PaymentManagementUseCase paymentManagementUseCase) {
        this.paymentManagementUseCase = paymentManagementUseCase;
    }

    public SunatReniecController(ElectronicBillingUseCase electronicBillingUseCase,
                                 IdentityDocumentLookupUseCase identityLookupUseCase,
                                 OrderManagementUseCase orderManagementUseCase,
                                 OrderNotificationUseCase orderNotificationUseCase,
                                 SecurityUtils securityUtils,
                                 UsuarioMapper usuarioMapper) {
        this.electronicBillingUseCase = electronicBillingUseCase;
        this.identityLookupUseCase = identityLookupUseCase;
        this.orderManagementUseCase = orderManagementUseCase;
        this.orderNotificationUseCase = orderNotificationUseCase;
        this.securityUtils = securityUtils;
        this.usuarioMapper = usuarioMapper;
    }

    @GetMapping("/dni/{dni}")
    public ResponseEntity<ApiResponse<DniLookupDTO>> consultarDni(@PathVariable("dni") String dni) {
        DniLookupDTO resultado = identityLookupUseCase.consultarDni(dni);
        return ResponseEntity.ok(ApiResponse.success(resultado, "Consulta RENIEC exitosa"));
    }

    @GetMapping("/ruc/{ruc}")
    public ResponseEntity<ApiResponse<RucLookupDTO>> consultarRuc(@PathVariable("ruc") String ruc) {
        RucLookupDTO resultado = identityLookupUseCase.consultarRuc(ruc);
        return ResponseEntity.ok(ApiResponse.success(resultado, "Consulta SUNAT RUC exitosa"));
    }

    @PostMapping("/configurar-ruc")
    public ResponseEntity<ApiResponse<UsuarioDTO>> configurarRuc(@RequestBody ConfigurarRucRequestDTO body) {
        Integer currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Debe iniciar sesi\u00f3n para vincular su RUC."));
        }
        String ruc = body != null && body.ruc() != null ? body.ruc().trim() : null;
        Boolean rucVerified = body != null && Boolean.TRUE.equals(body.rucVerified());
        String razonSocial = body != null && body.razonSocial() != null ? body.razonSocial().trim() : null;
        String direccionFiscal = body != null && body.direccionFiscal() != null ? body.direccionFiscal().trim() : null;

        Usuario actualizado = identityLookupUseCase.configurarRucUsuario(
                currentUserId.longValue(), ruc, rucVerified, razonSocial, direccionFiscal);
        return ResponseEntity.ok(ApiResponse.success(
                usuarioMapper.toDto(actualizado),
                "RUC verificado y vinculado a tu cuenta para futuras Facturas Electr\u00f3nicas FFF1."));
    }

    @PostMapping("/configurar-dni")
    public ResponseEntity<ApiResponse<UsuarioDTO>> configurarDni(@RequestBody ConfigurarDniRequestDTO body) {
        Integer currentUserId = securityUtils.getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(ApiResponse.error("Debe iniciar sesi\u00f3n para vincular su DNI."));
        }
        String dni = body != null && body.dni() != null ? body.dni().trim() : null;
        Boolean ageVerified = body != null && Boolean.TRUE.equals(body.ageVerified());
        String name = body != null && body.name() != null ? body.name().trim() : null;

        Usuario actualizado = identityLookupUseCase.configurarDniUsuario(currentUserId.longValue(), dni, ageVerified, name);
        return ResponseEntity.ok(ApiResponse.success(
                usuarioMapper.toDto(actualizado),
                "DNI verificado y vinculado a tu cuenta para futuras Boletas Electr\u00f3nicas."));
    }

    @PostMapping("/boleta/order/{orderId}/emitir")
    public ResponseEntity<ApiResponse<BoletaEmisionDTO>> emitirBoletaPedido(
            @PathVariable("orderId") Integer orderId,
            @RequestBody(required = false) EmitirBoletaRequestDTO body) {

        Optional<Order> orderOpt = orderManagementUseCase.obtenerPorId(orderId);
        if (orderOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Pedido no encontrado"));
        }
        Order order = orderOpt.get();
        if (!securityUtils.isAdmin()) {
            Integer currentUserId = securityUtils.getCurrentUserId();
            if (currentUserId == null || !order.belongsTo(currentUserId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body(ApiResponse.error("No tienes permiso para emitir la boleta de este pedido"));
            }
        }

        String ruc = body != null && body.ruc() != null && !body.ruc().isBlank() ? body.ruc().trim() : null;
        String dni = body != null && body.dni() != null && !body.dni().isBlank() ? body.dni().trim() : null;
        String documento = ruc != null ? ruc : dni;
        Integer tipoComprobante = body != null ? body.tipoComprobante() : null;
        if (tipoComprobante == null && ruc != null) {
            tipoComprobante = 1;
        }
        String nombre = body != null && body.nombre() != null ? body.nombre().trim() : null;
        String direccion = body != null && body.direccion() != null ? body.direccion().trim() : null;
        Boolean rucVerified = securityUtils.isAdmin() ? Boolean.TRUE : (body != null ? body.rucVerified() : null);
        boolean enviarCorreo = body == null || !Boolean.FALSE.equals(body.enviarCorreo());

        BoletaEmisionDTO result = electronicBillingUseCase.emitirComprobanteParaPedido(
                orderId, tipoComprobante, documento, nombre, direccion, rucVerified);

        Order refreshed = orderManagementUseCase.obtenerPorId(orderId).orElse(order);
        if (refreshed.getStatus() != Order.OrderStatus.DELIVERED
                && refreshed.getStatus() != Order.OrderStatus.CANCELLED) {
            refreshed.setStatus(Order.OrderStatus.DELIVERED);
            orderManagementUseCase.actualizarOrder(orderId, refreshed);
        }
        if (paymentManagementUseCase != null) {
            paymentManagementUseCase.updateStatusByOrderIdIfPresent(orderId, Payment.PaymentStatus.PAID);
        }

        if (enviarCorreo && orderNotificationUseCase != null) {
            try {
                orderNotificationUseCase.sendBoletaEmailForOrder(orderId);
            } catch (Exception ignored) {
            }
        }

        boolean esFactura = refreshed.getReceipt().isFactura()
                || (result.serie() != null && result.serie().startsWith("F"));
        String tipoLabel = esFactura ? "Factura Electr\u00f3nica " : "Boleta de Venta Electr\u00f3nica ";

        return ResponseEntity.ok(ApiResponse.success(
                result,
                tipoLabel + result.comprobante() + " emitida y pedido marcado como Entregado."));
    }

    @GetMapping("/boleta/order/{orderId}/pdf")
    public ResponseEntity<byte[]> descargarPdfBoleta(
            @PathVariable("orderId") Integer orderId,
            @RequestParam(value = "download", defaultValue = "false") boolean download) {

        Optional<Order> orderOpt = orderManagementUseCase.obtenerPorId(orderId);
        if (orderOpt.isEmpty()) {
            throw new BadRequestException("Pedido no encontrado");
        }
        Order order = orderOpt.get();
        if (!securityUtils.isAdmin()) {
            Integer currentUserId = securityUtils.getCurrentUserId();
            if (currentUserId == null || !order.belongsTo(currentUserId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
        }

        byte[] pdfBytes = electronicBillingUseCase.obtenerPdfBoleta(orderId);
        Order refreshed = orderManagementUseCase.obtenerPorId(orderId).orElse(order);
        boolean esFactura = refreshed.getReceipt().isFactura();
        String serie = refreshed.getBoletaSerie() != null ? refreshed.getBoletaSerie() : (esFactura ? "FFF1" : "BBB1");
        int num = refreshed.getBoletaNumero() != null ? refreshed.getBoletaNumero() : orderId;
        String prefix = esFactura ? "Factura" : "Boleta";
        String filename = String.format("%s_%s-%06d.pdf", prefix, serie, num);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        ContentDisposition disposition = ContentDisposition.builder(download ? "attachment" : "inline")
                .filename(filename, StandardCharsets.UTF_8)
                .build();
        headers.setContentDisposition(disposition);

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }

    @PostMapping("/nota-credito/order/{orderId}/emitir")
    public ResponseEntity<ApiResponse<NotaCreditoEmisionDTO>> emitirNotaCreditoPedido(
            @PathVariable("orderId") Integer orderId,
            @RequestBody(required = false) EmitirNotaCreditoRequestDTO body) {
        if (!securityUtils.isAdmin()) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(ApiResponse.error("Solo administradores pueden emitir Notas de Cr\u00e9dito Electr\u00f3nicas."));
        }

        Optional<Order> orderOpt = orderManagementUseCase.obtenerPorId(orderId);
        if (orderOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(ApiResponse.error("Pedido no encontrado"));
        }

        String motivo = body != null && body.motivo() != null ? body.motivo().trim() : null;
        boolean enviarCorreo = body == null || !Boolean.FALSE.equals(body.enviarCorreo());

        NotaCreditoEmisionDTO result = electronicBillingUseCase.emitirNotaCreditoParaPedido(orderId, motivo);

        Order refreshed = orderManagementUseCase.obtenerPorId(orderId).orElse(orderOpt.get());
        if (refreshed.getStatus() != Order.OrderStatus.CANCELLED) {
            refreshed.setStatus(Order.OrderStatus.CANCELLED);
            orderManagementUseCase.actualizarOrder(orderId, refreshed);
        }
        if (paymentManagementUseCase != null) {
            paymentManagementUseCase.updateStatusByOrderIdIfPresent(orderId, Payment.PaymentStatus.FAILED);
        }

        if (enviarCorreo && orderNotificationUseCase != null) {
            try {
                orderNotificationUseCase.sendNotaCreditoEmailForOrder(orderId);
            } catch (Exception ignored) {
            }
        }

        return ResponseEntity.ok(ApiResponse.success(
                result,
                "Nota de Cr\u00e9dito Electr\u00f3nica " + result.comprobante()
                        + " emitida correctamente anulando Boleta " + result.boletaModificadaComprobante() + "."
        ));
    }

    @GetMapping("/nota-credito/order/{orderId}/pdf")
    public ResponseEntity<byte[]> descargarPdfNotaCredito(
            @PathVariable("orderId") Integer orderId,
            @RequestParam(value = "download", defaultValue = "false") boolean download) {
        Optional<Order> orderOpt = orderManagementUseCase.obtenerPorId(orderId);
        if (orderOpt.isEmpty()) {
            throw new BadRequestException("Pedido no encontrado");
        }
        Order order = orderOpt.get();
        if (!securityUtils.isAdmin()) {
            Integer currentUserId = securityUtils.getCurrentUserId();
            if (currentUserId == null || !order.belongsTo(currentUserId)) {
                return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
            }
        }

        byte[] pdfBytes = electronicBillingUseCase.obtenerPdfNotaCredito(orderId);
        Order refreshed = orderManagementUseCase.obtenerPorId(orderId).orElse(order);
        String serie = refreshed.getNcSerie() != null ? refreshed.getNcSerie() : "FFF1";
        int num = refreshed.getNcNumero() != null ? refreshed.getNcNumero() : orderId;
        String filename = String.format("NotaCredito_%s-%06d.pdf", serie, num);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        ContentDisposition disposition = ContentDisposition.builder(download ? "attachment" : "inline")
                .filename(filename, StandardCharsets.UTF_8)
                .build();
        headers.setContentDisposition(disposition);

        return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);
    }
}
