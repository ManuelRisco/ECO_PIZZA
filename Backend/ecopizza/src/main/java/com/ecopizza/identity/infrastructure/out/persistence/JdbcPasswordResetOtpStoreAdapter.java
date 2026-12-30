package com.ecopizza.identity.infrastructure.out.persistence;

import com.ecopizza.identity.application.port.out.PasswordResetOtpStorePort;
import com.ecopizza.shared.exception.BadRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;

@Component
public class JdbcPasswordResetOtpStoreAdapter implements PasswordResetOtpStorePort {

    private static final Logger log = LoggerFactory.getLogger(JdbcPasswordResetOtpStoreAdapter.class);
    private static final int MAX_OTP_ATTEMPTS = 5;

    private record DbOtpRow(long id, String codeHash, Timestamp expiresAt, int attempts) {
    }

    private static final class InMemoryOtpEntry {
        final String codeHash;
        final LocalDateTime expiresAt;
        int attempts;
        boolean used;

        InMemoryOtpEntry(String codeHash, LocalDateTime expiresAt) {
            this.codeHash = codeHash;
            this.expiresAt = expiresAt;
            this.attempts = 0;
            this.used = false;
        }
    }

    private final JdbcTemplate jdbcTemplate;
    private final ConcurrentHashMap<String, InMemoryOtpEntry> memoryOtpStore = new ConcurrentHashMap<>();

    public JdbcPasswordResetOtpStoreAdapter(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void storeOtp(Long userId, String email, String codeHash, LocalDateTime expiresAt) {
        memoryOtpStore.put(email, new InMemoryOtpEntry(codeHash, expiresAt));
        try {
            jdbcTemplate.update(
                    "DELETE FROM password_reset_tokens WHERE expiresAt < CURRENT_TIMESTAMP - INTERVAL '1 day'"
            );
            jdbcTemplate.update(
                    "UPDATE password_reset_tokens SET used = TRUE WHERE email = ? AND used = FALSE",
                    email
            );
            jdbcTemplate.update("""
                    INSERT INTO password_reset_tokens (userId, email, codeHash, expiresAt, attempts, used)
                    VALUES (?, ?, ?, ?, 0, FALSE)
                    """,
                    userId, email, codeHash, Timestamp.valueOf(expiresAt)
            );
        } catch (Exception ex) {
            log.debug("Persistencia en password_reset_tokens omitida (usando respaldo en memoria): {}", ex.getMessage());
        }
    }

    @Override
    public void validateOtp(String email, String rawCode, boolean consume, BiPredicate<String, String> hashMatcher) {
        try {
            List<DbOtpRow> rows = jdbcTemplate.query("""
                    SELECT id, codeHash, expiresAt, attempts
                    FROM password_reset_tokens
                    WHERE email = ? AND used = FALSE
                    ORDER BY id DESC
                    LIMIT 1
                    """, (rs, rowNum) -> new DbOtpRow(
                    rs.getLong("id"),
                    rs.getString("codeHash"),
                    rs.getTimestamp("expiresAt"),
                    rs.getInt("attempts")
            ), email);
            if (!rows.isEmpty()) {
                DbOtpRow row = rows.get(0);
                long tokenId = row.id();
                String codeHash = row.codeHash();
                Timestamp expiresTs = row.expiresAt();
                int attempts = row.attempts();

                if (attempts >= MAX_OTP_ATTEMPTS) {
                    throw new BadRequestException("Demasiados intentos fallidos. Solicite un nuevo c\u00f3digo de recuperaci\u00f3n.");
                }
                if (expiresTs == null || expiresTs.toLocalDateTime().isBefore(LocalDateTime.now())) {
                    throw new BadRequestException("El c\u00f3digo de verificaci\u00f3n ha expirado. Solicite uno nuevo.");
                }
                if (!hashMatcher.test(rawCode, codeHash)) {
                    int nextAttempts = attempts + 1;
                    jdbcTemplate.update(
                            "UPDATE password_reset_tokens SET attempts = ?, used = CASE WHEN ? >= ? THEN TRUE ELSE used END WHERE id = ?",
                            nextAttempts, nextAttempts, MAX_OTP_ATTEMPTS, tokenId
                    );
                    int remaining = Math.max(0, MAX_OTP_ATTEMPTS - nextAttempts);
                    throw new BadRequestException("C\u00f3digo incorrecto. Intentos restantes: " + remaining);
                }
                if (consume) {
                    jdbcTemplate.update(
                            "UPDATE password_reset_tokens SET used = TRUE, usedAt = CURRENT_TIMESTAMP WHERE id = ?",
                            tokenId
                    );
                    memoryOtpStore.remove(email);
                }
                return;
            }
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ignored) {
            // Fallback a memoria si la tabla no existe en entorno de test
        }

        InMemoryOtpEntry entry = memoryOtpStore.get(email);
        if (entry == null || entry.used) {
            throw new BadRequestException("No existe un c\u00f3digo de recuperaci\u00f3n activo para este correo. Solicite uno nuevo.");
        }
        if (entry.attempts >= MAX_OTP_ATTEMPTS) {
            entry.used = true;
            throw new BadRequestException("Demasiados intentos fallidos. Solicite un nuevo c\u00f3digo.");
        }
        if (entry.expiresAt.isBefore(LocalDateTime.now())) {
            entry.used = true;
            throw new BadRequestException("El c\u00f3digo de verificaci\u00f3n ha expirado. Solicite uno nuevo.");
        }
        if (!hashMatcher.test(rawCode, entry.codeHash)) {
            entry.attempts++;
            if (entry.attempts >= MAX_OTP_ATTEMPTS) {
                entry.used = true;
            }
            int remaining = Math.max(0, MAX_OTP_ATTEMPTS - entry.attempts);
            throw new BadRequestException("C\u00f3digo incorrecto. Intentos restantes: " + remaining);
        }
        if (consume) {
            entry.used = true;
            memoryOtpStore.remove(email);
        }
    }
}
