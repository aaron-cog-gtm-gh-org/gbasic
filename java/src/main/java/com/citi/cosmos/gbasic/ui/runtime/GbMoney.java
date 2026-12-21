package com.citi.cosmos.gbasic.ui.runtime;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Exact BigDecimal-backed monetary value mirroring gBASIC's currency-typed money.
 * Never uses double or float for monetary arithmetic or display.
 */
public final class GbMoney {
    private final String currency;
    private final int minorDigits;
    private final BigDecimal amount;

    private GbMoney(String currency, int minorDigits, BigDecimal amount) {
        this.currency = Objects.requireNonNull(currency, "currency");
        this.minorDigits = minorDigits;
        this.amount = amount.setScale(minorDigits, RoundingMode.HALF_EVEN);
    }

    public static GbMoney of(String currency, String decimalText) {
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(decimalText, "decimalText");
        String cleaned = decimalText.trim().replace(",", "");
        if (cleaned.startsWith("$") || cleaned.startsWith(currency)) {
            cleaned = cleaned.replaceFirst("^(\\$|" + currency + ")\\s*", "");
        }
        return new GbMoney(currency, minorDigitsFor(currency), new BigDecimal(cleaned));
    }

    public static GbMoney of(String currency, BigDecimal value) {
        Objects.requireNonNull(value, "value");
        return new GbMoney(currency, minorDigitsFor(currency), value);
    }

    public static int minorDigitsFor(String currency) {
        return switch (currency) {
            case "JPY", "KRW", "VND", "CLP" -> 0;
            case "BHD", "IQD", "JOD", "KWD", "LYD", "OMR", "TND" -> 3;
            default -> 2;
        };
    }

    public String currency() {
        return currency;
    }

    public BigDecimal amount() {
        return amount;
    }

    public String format() {
        return amount.setScale(minorDigits, RoundingMode.HALF_EVEN).toPlainString();
    }

    @Override
    public String toString() {
        return format();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof GbMoney other)) return false;
        return currency.equals(other.currency) && amount.compareTo(other.amount) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(currency, amount.stripTrailingZeros());
    }
}
