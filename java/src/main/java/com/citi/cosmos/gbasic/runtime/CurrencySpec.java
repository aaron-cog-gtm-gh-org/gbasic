package com.citi.cosmos.gbasic.runtime;

import java.util.Objects;

/**
 * Currency metadata matching gBASIC's CurrencyDef (src/currency_table.h).
 * Storage scale is always {@code minorExponent + GUARD_DIGITS}.
 */
public final class CurrencySpec {
    public static final int GUARD_DIGITS = 4;

    private final String code;
    private final int minorExponent;

    public CurrencySpec(String code, int minorExponent) {
        if (code == null || code.isBlank()) {
            throw new GbMoneyException("currency code must not be empty");
        }
        if (minorExponent < 0 || minorExponent > 6) {
            throw new GbMoneyException("currency exponent out of range: " + minorExponent);
        }
        this.code = code;
        this.minorExponent = minorExponent;
    }

    public String code() {
        return code;
    }

    public int minorExponent() {
        return minorExponent;
    }

    public int storageScale() {
        return minorExponent + GUARD_DIGITS;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof CurrencySpec other)) {
            return false;
        }
        return minorExponent == other.minorExponent && code.equals(other.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code, minorExponent);
    }

    @Override
    public String toString() {
        return code;
    }
}
