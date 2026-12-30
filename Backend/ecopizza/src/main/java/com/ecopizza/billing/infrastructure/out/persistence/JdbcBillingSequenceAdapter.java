package com.ecopizza.billing.infrastructure.out.persistence;

import com.ecopizza.billing.application.port.out.BillingSequencePort;
import com.ecopizza.ordering.application.dto.OrderCompleteDTO;
import com.ecopizza.ordering.application.port.out.OrderReadPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class JdbcBillingSequenceAdapter implements BillingSequencePort {

    private final JdbcTemplate jdbcTemplate;
    private final OrderReadPort orderReadPort;

    public JdbcBillingSequenceAdapter(JdbcTemplate jdbcTemplate, OrderReadPort orderReadPort) {
        this.jdbcTemplate = jdbcTemplate;
        this.orderReadPort = orderReadPort;
    }

    @Override
    public int determineNextBoletaNumero() {
        try {
            Integer maxDb = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(MAX(boleta_numero), 2) FROM orders WHERE boleta_serie = 'BBB1'",
                    Integer.class
            );
            return (maxDb != null ? Math.max(maxDb, 2) : 2) + 1;
        } catch (Exception e) {
            return 3;
        }
    }

    @Override
    public int determineNextFacturaNumero(String serie) {
        try {
            Integer maxDb = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(MAX(boleta_numero), 0) FROM orders WHERE boleta_serie = ? AND boleta_tipo_comprobante = 1",
                    Integer.class,
                    serie
            );
            return (maxDb != null ? maxDb : 0) + 1;
        } catch (Exception e) {
            return 1;
        }
    }

    @Override
    public int determineNextNotaCreditoNumero(String serie) {
        try {
            Integer maxDb = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(MAX(nc_numero), 0) FROM orders WHERE nc_serie = ?",
                    Integer.class,
                    serie
            );
            return (maxDb != null ? maxDb : 0) + 1;
        } catch (Exception e) {
            return 1;
        }
    }

    @Override
    public List<OrderCompleteDTO.OrderItemCompleteDTO> loadOrderItemsForReceipt(Integer orderId) {
        return orderReadPort.findCompleteOrderItems(orderId);
    }
}
