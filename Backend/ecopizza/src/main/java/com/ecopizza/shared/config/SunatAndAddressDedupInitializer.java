package com.ecopizza.shared.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.util.Locale;

/**
 * Inicializa de forma idempotente las columnas de DNI (RENIEC), Boleta/Factura/Nota de Crédito (SUNAT / Nubefact),
 * las tablas de caché local y limpia direcciones duplicadas en PostgreSQL (Supabase/local).
 */
@Component
@Order(10)
public class SunatAndAddressDedupInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SunatAndAddressDedupInitializer.class);

    private final JdbcTemplate jdbcTemplate;
    private final DataSource dataSource;

    public SunatAndAddressDedupInitializer(JdbcTemplate jdbcTemplate, DataSource dataSource) {
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
    }

    @Override
    public void run(String... args) {
        if (!isPostgreSql()) {
            return;
        }
        try {
            ensureUserDniColumns();
            ensureOrderBoletaColumns();
            ensureReniecCacheTable();
            ensureSunatRucCacheTable();
            deduplicateCustomerAddresses();
        } catch (Exception e) {
            log.error("Error durante la inicialización de columnas SUNAT/RENIEC y deduplicación de direcciones: {}", e.getMessage(), e);
        }
    }

    private void ensureUserDniColumns() {
        String[] ddlStatements = new String[]{
            "ALTER TABLE users ADD COLUMN IF NOT EXISTS dni VARCHAR(15) NULL;",
            "ALTER TABLE users ADD COLUMN IF NOT EXISTS age_verified BOOLEAN NOT NULL DEFAULT FALSE;",
            "ALTER TABLE users ADD COLUMN IF NOT EXISTS ruc VARCHAR(15) NULL;",
            "ALTER TABLE users ADD COLUMN IF NOT EXISTS ruc_razon_social VARCHAR(255) NULL;",
            "ALTER TABLE users ADD COLUMN IF NOT EXISTS ruc_direccion VARCHAR(300) NULL;",
            "ALTER TABLE users ADD COLUMN IF NOT EXISTS ruc_verified BOOLEAN NOT NULL DEFAULT FALSE;"
        };
        for (String sql : ddlStatements) {
            jdbcTemplate.execute(sql);
        }
    }

    private void ensureOrderBoletaColumns() {
        String[] ddlStatements = new String[]{
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS wants_boleta BOOLEAN NOT NULL DEFAULT FALSE;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_tipo_comprobante INTEGER NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_serie VARCHAR(10) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_numero INTEGER NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_cliente_dni VARCHAR(15) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_cliente_nombre VARCHAR(200) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_cliente_direccion VARCHAR(255) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_pdf_url VARCHAR(500) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_xml_url VARCHAR(500) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_cdr_url VARCHAR(500) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_enlace VARCHAR(500) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_hash VARCHAR(255) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_qr VARCHAR(500) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_estado VARCHAR(40) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_error VARCHAR(500) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_total_gravada NUMERIC(10,2) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_total_igv NUMERIC(10,2) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS boleta_emitida_at TIMESTAMP NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS nc_serie VARCHAR(10) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS nc_numero INTEGER NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS nc_tipo_nota INTEGER NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS nc_motivo VARCHAR(255) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS nc_pdf_url VARCHAR(500) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS nc_xml_url VARCHAR(500) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS nc_cdr_url VARCHAR(500) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS nc_enlace VARCHAR(500) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS nc_hash VARCHAR(255) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS nc_qr VARCHAR(500) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS nc_estado VARCHAR(40) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS nc_error VARCHAR(500) NULL;",
            "ALTER TABLE orders ADD COLUMN IF NOT EXISTS nc_emitida_at TIMESTAMP NULL;"
        };
        for (String sql : ddlStatements) {
            jdbcTemplate.execute(sql);
        }
    }

    private void ensureReniecCacheTable() {
        jdbcTemplate.execute("""
            CREATE TABLE IF NOT EXISTS reniec_dni_cache (
                dni VARCHAR(15) NOT NULL PRIMARY KEY,
                nombres VARCHAR(120) NOT NULL,
                apellido_paterno VARCHAR(120) NOT NULL,
                apellido_materno VARCHAR(120) NOT NULL,
                nombre_completo VARCHAR(255) NOT NULL,
                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
            """);
        jdbcTemplate.execute("""
            INSERT INTO reniec_dni_cache (dni, nombres, apellido_paterno, apellido_materno, nombre_completo)
            VALUES ('76949746', 'MANUEL FABRIZZIO', 'RISCO', 'GIL', 'MANUEL FABRIZZIO RISCO GIL')
            ON CONFLICT (dni) DO NOTHING
            """);
    }

    private void ensureSunatRucCacheTable() {
        jdbcTemplate.execute("""
            CREATE TABLE IF NOT EXISTS sunat_ruc_cache (
                ruc VARCHAR(15) NOT NULL PRIMARY KEY,
                razon_social VARCHAR(255) NOT NULL,
                direccion VARCHAR(300) NULL,
                estado VARCHAR(60) NULL,
                condicion VARCHAR(60) NULL,
                distrito VARCHAR(120) NULL,
                provincia VARCHAR(120) NULL,
                departamento VARCHAR(120) NULL,
                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
            )
            """);
    }

    private void deduplicateCustomerAddresses() {
        int updatedOrders = jdbcTemplate.update("""
            WITH AddressGroups AS (
                SELECT
                    id,
                    userId,
                    MIN(id) OVER (
                        PARTITION BY
                            userId,
                            LOWER(TRIM(COALESCE(line1, ''))),
                            LOWER(TRIM(COALESCE(city, ''))),
                            LOWER(TRIM(COALESCE(district, '')))
                    ) AS canonical_id
                FROM addresses
                WHERE deletedAt IS NULL
            )
            UPDATE orders o
            SET addressId = ag.canonical_id
            FROM AddressGroups ag
            WHERE o.addressId = ag.id
              AND ag.id <> ag.canonical_id
            """);

        int removedDuplicates = jdbcTemplate.update("""
            WITH AddressGroups AS (
                SELECT
                    id,
                    MIN(id) OVER (
                        PARTITION BY
                            userId,
                            LOWER(TRIM(COALESCE(line1, ''))),
                            LOWER(TRIM(COALESCE(city, ''))),
                            LOWER(TRIM(COALESCE(district, '')))
                    ) AS canonical_id
                FROM addresses
                WHERE deletedAt IS NULL
            )
            DELETE FROM addresses a
            USING AddressGroups ag
            WHERE a.id = ag.id
              AND ag.id <> ag.canonical_id
              AND NOT EXISTS (SELECT 1 FROM orders o WHERE o.addressId = a.id)
            """);

        if (updatedOrders > 0 || removedDuplicates > 0) {
            log.info("Deduplicación de direcciones completada: {} pedidos reasignados a dirección canónica, {} direcciones duplicadas eliminadas.",
                    updatedOrders, removedDuplicates);
        }
    }

    private boolean isPostgreSql() {
        try (Connection conn = dataSource.getConnection()) {
            String productName = conn.getMetaData().getDatabaseProductName();
            return productName != null && productName.toLowerCase(Locale.ROOT).contains("postgresql");
        } catch (Exception e) {
            return false;
        }
    }
}
