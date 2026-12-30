package com.ecopizza.payments.infrastructure.in.web;

import com.ecopizza.payments.application.dto.MercadoPagoConfigDTO;
import com.ecopizza.payments.application.port.in.PaymentGatewayUseCase;
import com.ecopizza.shared.api.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/payments/mercadopago")
public class MercadoPagoController {

    private final PaymentGatewayUseCase paymentGatewayUseCase;

    public MercadoPagoController(PaymentGatewayUseCase paymentGatewayUseCase) {
        this.paymentGatewayUseCase = paymentGatewayUseCase;
    }

    /**
     * Expone únicamente la configuración pública de Mercado Pago (Public Key, moneda PEN, estado).
     * El Access Token nunca se expone al frontend.
     */
    @GetMapping("/config")
    public ResponseEntity<ApiResponse<MercadoPagoConfigDTO>> obtenerConfiguracion() {
        return ResponseEntity.ok(ApiResponse.success(
                paymentGatewayUseCase.obtenerConfiguracionPublica(),
                "Configuraci\u00f3n de pasarela Mercado Pago obtenida"
        ));
    }
}
