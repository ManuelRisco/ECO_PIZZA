package com.ecopizza.shared.domain;

import com.ecopizza.shared.domain.valueobject.DocumentNumber;
import com.ecopizza.shared.domain.valueobject.EmailAddress;
import com.ecopizza.shared.domain.valueobject.Money;
import com.ecopizza.shared.domain.valueobject.PageQuery;
import com.ecopizza.shared.domain.valueobject.PageResult;
import com.ecopizza.shared.exception.BadRequestException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Shared Value Objects - Pruebas puras de dominio DDD")
class SharedValueObjectsTest {

    @Test
    @DisplayName("Money realiza aritm\u00e9tica segura, redondeo, piso cero y predicados de signo")
    void moneyOperationsAndInvariants() {
        assertEquals(new BigDecimal("0.00"), Money.ZERO.amount());
        assertEquals(new BigDecimal("0.00"), Money.ofNullableZero(null).amount());

        Money a = Money.of(new BigDecimal("25.505"));
        assertEquals(new BigDecimal("25.51"), a.scaled().amount());

        Money sum = Money.of(new BigDecimal("10.00")).add(Money.of(new BigDecimal("5.25")));
        assertEquals(new BigDecimal("15.25"), sum.amount());

        Money diff = Money.of(new BigDecimal("10.00")).subtract(Money.of(new BigDecimal("15.00")));
        assertTrue(diff.isNegative());
        assertEquals(Money.ZERO, diff.maxZero());

        Money qtyTotal = Money.of(new BigDecimal("12.50")).multiply(3);
        assertEquals(new BigDecimal("37.50"), qtyTotal.scaled().amount());
        assertTrue(qtyTotal.isPositive());

        Money factorTotal = Money.of(new BigDecimal("100.00")).multiply(new BigDecimal("0.18"));
        assertEquals(new BigDecimal("18.00"), factorTotal.scaled().amount());
    }

    @Test
    @DisplayName("DocumentNumber valida DNI de 8 d\u00edgitos y RUC peruano de 11 d\u00edgitos")
    void documentNumberValidation() {
        DocumentNumber dni = DocumentNumber.dni(" 76949746 ");
        assertEquals("76949746", dni.value());
        assertTrue(dni.isDni());
        assertFalse(dni.isRuc());

        for (String prefix : List.of("10", "15", "16", "17", "20")) {
            DocumentNumber ruc = DocumentNumber.ruc(prefix + "538225763");
            assertTrue(ruc.isRuc());
            assertFalse(ruc.isDni());
        }

        assertEquals("20538225763", DocumentNumber.of("20538225763").value());
        assertThrows(BadRequestException.class, () -> DocumentNumber.dni("1234567"));
        assertThrows(BadRequestException.class, () -> DocumentNumber.ruc("99538225763"));
        assertThrows(BadRequestException.class, () -> DocumentNumber.of("   "));
    }

    @Test
    @DisplayName("EmailAddress normaliza a min\u00fasculas y rechaza formatos inv\u00e1lidos")
    void emailAddressNormalizationAndValidation() {
        EmailAddress email = EmailAddress.of("  Manuel.Risco@EcoPizza.COM ");
        assertEquals("manuel.risco@ecopizza.com", email.value());

        assertThrows(IllegalArgumentException.class, () -> EmailAddress.of(""));
        assertThrows(IllegalArgumentException.class, () -> EmailAddress.of("sin-arroba.com"));
        assertThrows(IllegalArgumentException.class, () -> EmailAddress.of("user@domain"));
    }

    @Test
    @DisplayName("PageQuery y PageResult validan l\u00edmites y calculan totalPages")
    void paginationValueObjects() {
        PageQuery query = PageQuery.of(1, 10);
        assertEquals(1, query.page());
        assertEquals(10, query.size());
        assertThrows(IllegalArgumentException.class, () -> PageQuery.of(-1, 10));
        assertThrows(IllegalArgumentException.class, () -> PageQuery.of(0, 0));

        PageResult<String> page = PageResult.of(List.of("A", "B"), 0, 2, 5);
        assertEquals(List.of("A", "B"), page.content());
        assertEquals(3, page.totalPages());
        assertEquals(5, page.totalElements());
    }
}
