package com.ecopizza.billing.infrastructure.out.persistence;

import com.ecopizza.billing.application.dto.DniLookupDTO;
import com.ecopizza.billing.application.dto.RucLookupDTO;
import com.ecopizza.billing.application.port.out.IdentityDocumentCachePort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
public class JdbcIdentityDocumentCacheAdapter implements IdentityDocumentCachePort {

    private final JdbcTemplate jdbcTemplate;

    public JdbcIdentityDocumentCacheAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public Optional<DniLookupDTO> findDniInDbCache(String dni) {
        try {
            List<DniLookupDTO> rows = jdbcTemplate.query("""
                SELECT dni, nombres, apellido_paterno, apellido_materno, nombre_completo
                FROM reniec_dni_cache
                WHERE dni = ?
                """, (rs, rowNum) -> new DniLookupDTO(
                    rs.getString("dni"),
                    rs.getString("nombres"),
                    rs.getString("apellido_paterno"),
                    rs.getString("apellido_materno"),
                    rs.getString("nombre_completo"),
                    "CACHE_RENIEC"
            ), dni);
            return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<DniLookupDTO> findDniInUsersTable(String dni) {
        try {
            List<DniLookupDTO> rows = jdbcTemplate.query("""
                SELECT dni, name
                FROM users
                WHERE dni = ? AND name IS NOT NULL AND TRIM(name) <> ''
                LIMIT 1
                """, (rs, rowNum) -> {
                String full = rs.getString("name").trim().toUpperCase(Locale.ROOT);
                return new DniLookupDTO(dni, full, "", "", full, "DB_USERS");
            }, dni);
            return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Override
    public void saveDniToDbCache(DniLookupDTO res) {
        try {
            jdbcTemplate.update("""
                INSERT INTO reniec_dni_cache (dni, nombres, apellido_paterno, apellido_materno, nombre_completo, updated_at)
                VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                ON CONFLICT (dni) DO UPDATE SET
                    nombres = EXCLUDED.nombres,
                    apellido_paterno = EXCLUDED.apellido_paterno,
                    apellido_materno = EXCLUDED.apellido_materno,
                    nombre_completo = EXCLUDED.nombre_completo,
                    updated_at = CURRENT_TIMESTAMP
                """,
                    res.dni(), res.nombres(), res.apellidoPaterno(), res.apellidoMaterno(), res.nombreCompleto()
            );
        } catch (Exception ignored) {
        }
    }

    @Override
    public Optional<RucLookupDTO> findRucInDbCache(String ruc) {
        try {
            List<RucLookupDTO> rows = jdbcTemplate.query("""
                SELECT ruc, razon_social, direccion, estado, condicion, distrito, provincia, departamento
                FROM sunat_ruc_cache
                WHERE ruc = ?
                """, (rs, rowNum) -> new RucLookupDTO(
                    rs.getString("ruc"),
                    rs.getString("razon_social"),
                    rs.getString("direccion"),
                    rs.getString("estado"),
                    rs.getString("condicion"),
                    rs.getString("distrito"),
                    rs.getString("provincia"),
                    rs.getString("departamento"),
                    "CACHE_SUNAT"
            ), ruc);
            return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<RucLookupDTO> findRucInUsersTable(String ruc) {
        try {
            List<RucLookupDTO> rows = jdbcTemplate.query("""
                SELECT ruc, ruc_razon_social, ruc_direccion
                FROM users
                WHERE ruc = ? AND ruc_razon_social IS NOT NULL AND TRIM(ruc_razon_social) <> ''
                LIMIT 1
                """, (rs, rowNum) -> new RucLookupDTO(
                    ruc,
                    rs.getString("ruc_razon_social").trim().toUpperCase(Locale.ROOT),
                    rs.getString("ruc_direccion") != null ? rs.getString("ruc_direccion").trim().toUpperCase(Locale.ROOT) : "",
                    "ACTIVO",
                    "HABIDO",
                    "",
                    "",
                    "",
                    "DB_USERS"
            ), ruc);
            return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
        } catch (Exception e) {
            return Optional.empty();
        }
    }

    @Override
    public void saveRucToDbCache(RucLookupDTO res) {
        try {
            jdbcTemplate.update("""
                INSERT INTO sunat_ruc_cache (ruc, razon_social, direccion, estado, condicion, distrito, provincia, departamento, updated_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
                ON CONFLICT (ruc) DO UPDATE SET
                    razon_social = EXCLUDED.razon_social,
                    direccion = EXCLUDED.direccion,
                    estado = EXCLUDED.estado,
                    condicion = EXCLUDED.condicion,
                    distrito = EXCLUDED.distrito,
                    provincia = EXCLUDED.provincia,
                    departamento = EXCLUDED.departamento,
                    updated_at = CURRENT_TIMESTAMP
                """,
                    res.ruc(), res.razonSocial(), res.direccion(), res.estado(), res.condicion(),
                    res.distrito(), res.provincia(), res.departamento()
            );
        } catch (Exception ignored) {
        }
    }
}
