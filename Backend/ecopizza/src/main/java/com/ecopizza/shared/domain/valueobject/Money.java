package com.ecopizza.shared.domain.valueobject;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public record Money(BigDecimal amount) {

    public static final Money ZERO = new Money(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));

    public Money {
        Objects.requireNonNull(amount, "El monto monetario no puede ser nulo");
    }

    public static Money of(BigDecimal value) {
        return value == null ? ZERO : new Money(value);
    }

    public static Money ofNullableZero(BigDecimal value) {
        return of(value).scaled();
    }

    public Money add(Money other) {
        return new Money(this.amount.add(other == null ? BigDecimal.ZERO : other.amount));
    }

    public Money subtract(Money other) {
        return new Money(this.amount.subtract(other == null ? BigDecimal.ZERO : other.amount));
    }

    public Money multiply(BigDecimal factor) {
        return new Money(this.amount.multiply(factor == null ? BigDecimal.ZERO : factor));
    }

    public Money multiply(int quantity) {
        return new Money(this.amount.multiply(BigDecimal.valueOf(quantity)));
    }

    public Money scaled() {
        return new Money(this.amount.setScale(2, RoundingMode.HALF_UP));
    }

    public Money maxZero() {
        return this.amount.compareTo(BigDecimal.ZERO) < 0 ? ZERO : this;
    }

    public boolean isNegative() {
        return this.amount.compareTo(BigDecimal.ZERO) < 0;
    }

    public boolean isPositive() {
        return this.amount.compareTo(BigDecimal.ZERO) > 0;
    }
}
