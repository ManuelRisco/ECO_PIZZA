package com.ecopizza.ordering.infrastructure.out.persistence;

import com.ecopizza.ordering.application.dto.OrderCompleteDTO;
import com.ecopizza.ordering.application.port.out.OrderReadPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
public class JdbcOrderReadAdapter implements OrderReadPort {

    private static final String ITEM_TYPE_EXTRA = "EXTRA";

    private static final String BASE_ORDER_SELECT = """
            SELECT o.id AS order_id, o.delivery_type, o.status, o.subtotal, o.deliveryFee, o.discount, o.promo_code, o.total, o.notes, o.estimatedDelivery, o.createdAt AS order_date,
                   o.wants_boleta, o.boleta_tipo_comprobante, o.boleta_serie, o.boleta_numero, o.boleta_cliente_dni, o.boleta_cliente_nombre, o.boleta_cliente_direccion,
                   o.boleta_pdf_url, o.boleta_xml_url, o.boleta_cdr_url, o.boleta_enlace, o.boleta_hash, o.boleta_qr, o.boleta_estado, o.boleta_error,
                   o.boleta_total_gravada, o.boleta_total_igv, o.boleta_emitida_at,
                   o.nc_serie, o.nc_numero, o.nc_tipo_nota, o.nc_motivo, o.nc_pdf_url, o.nc_xml_url, o.nc_cdr_url, o.nc_enlace, o.nc_hash, o.nc_qr, o.nc_estado, o.nc_error, o.nc_emitida_at,
                   u.id AS user_id, u.name AS customer_name, u.email AS customer_email, u.phone AS customer_phone, u.dni AS customer_dni, u.ruc AS customer_ruc,
                   a.id AS address_id, a.line1 AS address_line1, a.city AS address_city, a.district AS address_district, a.reference AS address_reference,
                   pm.id AS payment_method_id, pm.name AS payment_method_name
            FROM orders o
            INNER JOIN users u ON o.userId = u.id
            LEFT JOIN addresses a ON o.addressId = a.id
            LEFT JOIN payment_methods pm ON o.paymentMethodId = pm.id
            """;

    private final JdbcTemplate jdbcTemplate;

    public JdbcOrderReadAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public List<OrderCompleteDTO> findCompleteOrders(Integer userIdOrNull, int limit) {
        String sql = BASE_ORDER_SELECT
                + (userIdOrNull != null ? "WHERE o.userId = ? " : "")
                + "ORDER BY o.createdAt DESC LIMIT ?";

        List<Object> queryArgs = new ArrayList<>();
        if (userIdOrNull != null) {
            queryArgs.add(userIdOrNull);
        }
        queryArgs.add(limit);

        List<OrderCompleteDTO> orders = jdbcTemplate.query(sql, (rs, rowNum) -> mapOrderComplete(rs), queryArgs.toArray());
        if (orders.isEmpty()) {
            return orders;
        }

        List<Integer> orderIds = orders.stream().map(OrderCompleteDTO::getId).toList();
        Map<Integer, List<OrderCompleteDTO.OrderItemCompleteDTO>> itemsByOrder = new HashMap<>();
        List<Integer> allPizzaItemIds = new ArrayList<>();

        fetchOrderItemsBatch(orderIds, itemsByOrder, allPizzaItemIds);
        Map<Integer, List<String>> extrasMap = fetchItemExtras(allPizzaItemIds);
        assembleOrders(orders, itemsByOrder, extrasMap);

        return orders;
    }

    @Override
    public Optional<OrderCompleteDTO> findCompleteOrderById(Integer orderId) {
        if (orderId == null) {
            return Optional.empty();
        }
        String sql = BASE_ORDER_SELECT + "WHERE o.id = ?";
        List<OrderCompleteDTO> results = jdbcTemplate.query(sql, (rs, rowNum) -> mapOrderComplete(rs), orderId);
        if (results.isEmpty()) {
            return Optional.empty();
        }
        OrderCompleteDTO order = results.get(0);
        order.setItems(findCompleteOrderItems(orderId));
        return Optional.of(order);
    }

    @Override
    public List<OrderCompleteDTO.OrderItemCompleteDTO> findCompleteOrderItems(Integer orderId) {
        String sql = "SELECT oi.id, oi.pizzaId, oi.extraId, oi.item_type, p.name AS pizza_name, e.name AS extra_name, "
                + "oi.sizeId, s.name AS size_name, oi.quantity, oi.unitPrice, oi.lineTotal "
                + "FROM order_items oi "
                + "LEFT JOIN pizzas p ON oi.pizzaId = p.id "
                + "LEFT JOIN extras e ON oi.extraId = e.id "
                + "LEFT JOIN sizes s ON oi.sizeId = s.id "
                + "WHERE oi.orderId = ? ORDER BY oi.id";

        List<Integer> pizzaItemIds = new ArrayList<>();
        List<OrderCompleteDTO.OrderItemCompleteDTO> items = jdbcTemplate.query(sql, (rs, rowNum) -> {
            OrderCompleteDTO.OrderItemCompleteDTO item = mapOrderItem(rs);
            if (!ITEM_TYPE_EXTRA.equals(item.getItemType())) {
                pizzaItemIds.add(item.getId());
            }
            return item;
        }, orderId);

        Map<Integer, List<String>> extrasMap = fetchItemExtras(pizzaItemIds);
        for (OrderCompleteDTO.OrderItemCompleteDTO item : items) {
            if (!ITEM_TYPE_EXTRA.equals(item.getItemType())) {
                item.setExtras(extrasMap.getOrDefault(item.getId(), List.of()));
            }
        }
        return items;
    }

    private OrderCompleteDTO mapOrderComplete(ResultSet rs) throws SQLException {
        OrderCompleteDTO dto = new OrderCompleteDTO();
        dto.setId(rs.getInt("order_id"));
        dto.setUserId(rs.getInt("user_id"));
        dto.setUserName(rs.getString("customer_name"));
        dto.setUserEmail(rs.getString("customer_email"));
        dto.setUserPhone(rs.getString("customer_phone"));
        dto.setUserDni(rs.getString("customer_dni"));
        dto.setUserRuc(rs.getString("customer_ruc"));
        dto.setAddressId(rs.getObject("address_id") != null ? rs.getInt("address_id") : null);
        dto.setAddressLine1(rs.getString("address_line1"));
        dto.setAddressCity(rs.getString("address_city"));
        dto.setAddressDistrict(rs.getString("address_district"));
        dto.setAddressReference(rs.getString("address_reference"));
        dto.setDeliveryType(rs.getString("delivery_type"));
        dto.setStatus(rs.getString("status"));
        dto.setPaymentMethodId(rs.getObject("payment_method_id") != null ? rs.getInt("payment_method_id") : null);
        dto.setPaymentMethodName(rs.getString("payment_method_name"));
        dto.setSubtotal(rs.getBigDecimal("subtotal"));
        dto.setDeliveryFee(rs.getBigDecimal("deliveryFee"));
        dto.setDiscount(rs.getBigDecimal("discount") != null ? rs.getBigDecimal("discount") : BigDecimal.ZERO);
        dto.setPromoCode(rs.getString("promo_code"));
        dto.setTotal(rs.getBigDecimal("total"));
        dto.setNotes(rs.getString("notes"));
        Timestamp est = rs.getTimestamp("estimatedDelivery");
        dto.setEstimatedDelivery(est != null ? est.toLocalDateTime() : null);
        Timestamp created = rs.getTimestamp("order_date");
        dto.setCreatedAt(created != null ? created.toLocalDateTime() : null);

        dto.setWantsBoleta(rs.getObject("wants_boleta") != null && rs.getBoolean("wants_boleta"));
        dto.setBoletaTipoComprobante(rs.getObject("boleta_tipo_comprobante") != null ? rs.getInt("boleta_tipo_comprobante") : null);
        String serie = rs.getString("boleta_serie");
        Integer numero = rs.getObject("boleta_numero") != null ? rs.getInt("boleta_numero") : null;
        dto.setBoletaSerie(serie);
        dto.setBoletaNumero(numero);
        if (serie != null && numero != null) {
            dto.setBoletaComprobante(serie + "-" + String.format("%06d", numero));
        }
        dto.setBoletaClienteDni(rs.getString("boleta_cliente_dni"));
        dto.setBoletaClienteNombre(rs.getString("boleta_cliente_nombre"));
        dto.setBoletaClienteDireccion(rs.getString("boleta_cliente_direccion"));
        dto.setBoletaPdfUrl(rs.getString("boleta_pdf_url"));
        dto.setBoletaXmlUrl(rs.getString("boleta_xml_url"));
        dto.setBoletaCdrUrl(rs.getString("boleta_cdr_url"));
        dto.setBoletaEnlace(rs.getString("boleta_enlace"));
        dto.setBoletaHash(rs.getString("boleta_hash"));
        dto.setBoletaQr(rs.getString("boleta_qr"));
        dto.setBoletaEstado(rs.getString("boleta_estado"));
        dto.setBoletaError(rs.getString("boleta_error"));
        dto.setBoletaTotalGravada(rs.getBigDecimal("boleta_total_gravada"));
        dto.setBoletaTotalIgv(rs.getBigDecimal("boleta_total_igv"));
        Timestamp emitida = rs.getTimestamp("boleta_emitida_at");
        dto.setBoletaEmitidaAt(emitida != null ? emitida.toLocalDateTime() : null);

        String ncSerie = rs.getString("nc_serie");
        Integer ncNumero = rs.getObject("nc_numero") != null ? rs.getInt("nc_numero") : null;
        dto.setNcSerie(ncSerie);
        dto.setNcNumero(ncNumero);
        if (ncSerie != null && ncNumero != null) {
            dto.setNcComprobante(ncSerie + "-" + String.format("%06d", ncNumero));
        }
        dto.setNcTipoNota(rs.getObject("nc_tipo_nota") != null ? rs.getInt("nc_tipo_nota") : null);
        dto.setNcMotivo(rs.getString("nc_motivo"));
        dto.setNcPdfUrl(rs.getString("nc_pdf_url"));
        dto.setNcXmlUrl(rs.getString("nc_xml_url"));
        dto.setNcCdrUrl(rs.getString("nc_cdr_url"));
        dto.setNcEnlace(rs.getString("nc_enlace"));
        dto.setNcHash(rs.getString("nc_hash"));
        dto.setNcQr(rs.getString("nc_qr"));
        dto.setNcEstado(rs.getString("nc_estado"));
        dto.setNcError(rs.getString("nc_error"));
        Timestamp ncEmitida = rs.getTimestamp("nc_emitida_at");
        dto.setNcEmitidaAt(ncEmitida != null ? ncEmitida.toLocalDateTime() : null);
        return dto;
    }

    private OrderCompleteDTO.OrderItemCompleteDTO mapOrderItem(ResultSet rs) throws SQLException {
        OrderCompleteDTO.OrderItemCompleteDTO item = new OrderCompleteDTO.OrderItemCompleteDTO();
        item.setId(rs.getInt("id"));
        String itemType = rs.getString("item_type");
        item.setItemType(itemType != null ? itemType : "PIZZA");
        if (ITEM_TYPE_EXTRA.equalsIgnoreCase(itemType)) {
            item.setExtraId(rs.getObject("extraId") != null ? rs.getInt("extraId") : null);
            item.setExtraName(rs.getString("extra_name"));
            item.setPizzaName(rs.getString("extra_name"));
        } else {
            item.setPizzaId(rs.getObject("pizzaId") != null ? rs.getInt("pizzaId") : null);
            item.setPizzaName(rs.getString("pizza_name"));
            item.setSizeId(rs.getObject("sizeId") != null ? rs.getInt("sizeId") : null);
            item.setSizeName(rs.getString("size_name"));
        }
        item.setQuantity(rs.getInt("quantity"));
        item.setUnitPrice(rs.getBigDecimal("unitPrice"));
        item.setLineTotal(rs.getBigDecimal("lineTotal"));
        return item;
    }

    private void fetchOrderItemsBatch(List<Integer> orderIds,
                                      Map<Integer, List<OrderCompleteDTO.OrderItemCompleteDTO>> itemsByOrder,
                                      List<Integer> allPizzaItemIds) {
        String itemPlaceholders = orderIds.stream().map(id -> "?").collect(Collectors.joining(","));
        String itemSql = "SELECT oi.orderId, oi.id, oi.pizzaId, oi.extraId, oi.item_type, p.name AS pizza_name, e.name AS extra_name, "
                + "oi.sizeId, s.name AS size_name, oi.quantity, oi.unitPrice, oi.lineTotal "
                + "FROM order_items oi "
                + "LEFT JOIN pizzas p ON oi.pizzaId = p.id "
                + "LEFT JOIN extras e ON oi.extraId = e.id "
                + "LEFT JOIN sizes s ON oi.sizeId = s.id "
                + "WHERE oi.orderId IN (" + itemPlaceholders + ") ORDER BY oi.id";

        jdbcTemplate.query(itemSql, rs -> {
            int orderId = rs.getInt("orderId");
            OrderCompleteDTO.OrderItemCompleteDTO item = mapOrderItem(rs);
            if (!ITEM_TYPE_EXTRA.equalsIgnoreCase(item.getItemType())) {
                allPizzaItemIds.add(item.getId());
            }
            itemsByOrder.computeIfAbsent(orderId, k -> new ArrayList<>()).add(item);
        }, orderIds.toArray());
    }

    private Map<Integer, List<String>> fetchItemExtras(List<Integer> allPizzaItemIds) {
        Map<Integer, List<String>> extrasMap = new HashMap<>();
        if (!allPizzaItemIds.isEmpty()) {
            String extraPlaceholders = allPizzaItemIds.stream().map(id -> "?").collect(Collectors.joining(","));
            String extraSql = "SELECT orderItemId, ingredientName FROM order_item_extras WHERE orderItemId IN (" + extraPlaceholders + ") ORDER BY id";
            jdbcTemplate.query(extraSql, rs -> {
                extrasMap.computeIfAbsent(rs.getInt("orderItemId"), k -> new ArrayList<>())
                        .add(rs.getString("ingredientName"));
            }, allPizzaItemIds.toArray());
        }
        return extrasMap;
    }

    private void assembleOrders(List<OrderCompleteDTO> orders,
                                Map<Integer, List<OrderCompleteDTO.OrderItemCompleteDTO>> itemsByOrder,
                                Map<Integer, List<String>> extrasMap) {
        for (OrderCompleteDTO order : orders) {
            List<OrderCompleteDTO.OrderItemCompleteDTO> items = itemsByOrder.getOrDefault(order.getId(), List.of());
            for (OrderCompleteDTO.OrderItemCompleteDTO item : items) {
                if (!ITEM_TYPE_EXTRA.equalsIgnoreCase(item.getItemType())) {
                    item.setExtras(extrasMap.getOrDefault(item.getId(), List.of()));
                }
            }
            order.setItems(items);
        }
    }
}
