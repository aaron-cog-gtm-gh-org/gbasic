package com.citi.cosmos.gbasic.runtime;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Exact fixed-scale money value matching gBASIC's MoneyValue (src/eval.c).
 *
 * <p>Stores exact scaled units with {@link CurrencySpec#GUARD_DIGITS} (4) guard digits
 * below the currency's minor unit, backed by {@link BigDecimal} and enforced against
 * gBASIC's signed 64-bit scaled-unit ceiling ({@code Long.MIN_VALUE + 1 .. Long.MAX_VALUE}).
 */
public final class GbMoney implements Comparable<GbMoney> {
    private static final BigInteger MAX_UNITS = BigInteger.valueOf(Long.MAX_VALUE);
    private static final BigInteger MIN_UNITS = BigInteger.valueOf(Long.MIN_VALUE + 1L);

    private final CurrencySpec currency;
    private final BigDecimal amount;

    private GbMoney(CurrencySpec currency, BigDecimal amount) {
        this.currency = Objects.requireNonNull(currency, "currency");
        int scale = currency.storageScale();
        BigDecimal scaled = amount.setScale(scale, RoundingMode.UNNECESSARY);
        BigInteger units = scaled.unscaledValue();
        if (units.compareTo(MAX_UNITS) > 0 || units.compareTo(MIN_UNITS) < 0) {
            throw new GbMoneyException("money value is out of range");
        }
        this.amount = scaled;
    }

    /**
     * Parses authored decimal text digit-by-digit ({@code MONEY_EXCESS_REJECT}, src/eval.c:7426).
     * Rejects text with more fractional digits than {@code currency.storageScale()}.
     */
    public static GbMoney fromText(CurrencySpec currency, String text) {
        Objects.requireNonNull(currency, "currency");
        if (text == null) {
            throw new GbMoneyException("money text must not be null");
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty()) {
            throw new GbMoneyException("invalid money text");
        }
        BigDecimal parsed;
        try {
            parsed = new BigDecimal(trimmed);
        } catch (NumberFormatException ex) {
            throw new GbMoneyException("invalid money text: " + text);
        }
        int storageScale = currency.storageScale();
        if (countAuthoredFractionDigits(trimmed) > storageScale || parsed.scale() > storageScale) {
            throw new GbMoneyException(
                    currency.code()
                            + ": money text has more decimal places than the currency can store ("
                            + currency.code()
                            + " stores "
                            + storageScale
                            + ")");
        }
        return new GbMoney(currency, parsed.setScale(storageScale, RoundingMode.UNNECESSARY));
    }

    /**
     * Constructs money from an exact decimal literal (e.g., {@code same {USD}= 19.95}).
     */
    public static GbMoney fromLiteral(CurrencySpec currency, BigDecimal literal) {
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(literal, "literal");
        int storageScale = currency.storageScale();
        if (literal.scale() > storageScale) {
            throw new GbMoneyException(
                    currency.code()
                            + ": money text has more decimal places than the currency can store ("
                            + currency.code()
                            + " stores "
                            + storageScale
                            + ")");
        }
        return new GbMoney(currency, literal.setScale(storageScale, RoundingMode.UNNECESSARY));
    }

    /**
     * Constructs money from a computed decimal expression ({@code MONEY_EXCESS_ROUND},
     * src/eval.c:7427), rounding excess precision half-even to {@code currency.storageScale()}.
     */
    public static GbMoney fromComputed(CurrencySpec currency, BigDecimal computed) {
        Objects.requireNonNull(currency, "currency");
        Objects.requireNonNull(computed, "computed");
        BigDecimal rounded = computed.setScale(currency.storageScale(), RoundingMode.HALF_EVEN);
        return new GbMoney(currency, rounded);
    }

    /**
     * Constructs money directly from exact integer scaled units at {@code currency.storageScale()}.
     */
    public static GbMoney fromScaledUnits(CurrencySpec currency, long units) {
        Objects.requireNonNull(currency, "currency");
        if (units == Long.MIN_VALUE) {
            throw new GbMoneyException("money value is out of range");
        }
        return new GbMoney(currency, BigDecimal.valueOf(units, currency.storageScale()));
    }

    public CurrencySpec currency() {
        return currency;
    }

    public BigDecimal amount() {
        return amount;
    }

    public long scaledUnits() {
        return amount.unscaledValue().longValueExact();
    }

    public GbMoney add(GbMoney other) {
        Objects.requireNonNull(other, "other");
        if (!currency.code().equals(other.currency.code())) {
            throw new GbMoneyException(
                    "cannot add money in different currencies ("
                            + currency.code()
                            + " and "
                            + other.currency.code()
                            + ")");
        }
        return new GbMoney(currency, amount.add(other.amount));
    }

    public GbMoney subtract(GbMoney other) {
        Objects.requireNonNull(other, "other");
        if (!currency.code().equals(other.currency.code())) {
            throw new GbMoneyException(
                    "cannot subtract money in different currencies ("
                            + currency.code()
                            + " and "
                            + other.currency.code()
                            + ")");
        }
        return new GbMoney(currency, amount.subtract(other.amount));
    }

    public GbMoney multiply(BigDecimal factor) {
        Objects.requireNonNull(factor, "factor");
        BigDecimal product = amount.multiply(factor).setScale(currency.storageScale(), RoundingMode.HALF_EVEN);
        return new GbMoney(currency, product);
    }

    public GbMoney multiply(long factor) {
        return multiply(BigDecimal.valueOf(factor));
    }

    public GbMoney divide(BigDecimal divisor) {
        Objects.requireNonNull(divisor, "divisor");
        if (divisor.compareTo(BigDecimal.ZERO) == 0) {
            throw new GbMoneyException("division by zero");
        }
        BigDecimal quotient = amount.divide(divisor, currency.storageScale(), RoundingMode.HALF_EVEN);
        return new GbMoney(currency, quotient);
    }

    public GbMoney divide(long divisor) {
        return divide(BigDecimal.valueOf(divisor));
    }

    @Override
    public int compareTo(GbMoney other) {
        Objects.requireNonNull(other, "other");
        if (!currency.code().equals(other.currency.code())) {
            throw new GbMoneyException(
                    "cannot order money in different currencies ("
                            + currency.code()
                            + " and "
                            + other.currency.code()
                            + ")");
        }
        return amount.compareTo(other.amount);
    }

    /**
     * Exact equality matching gBASIC {@code a = b}: returns {@code false} across currencies
     * without throwing.
     */
    public boolean sameValue(GbMoney other) {
        if (other == null) {
            return false;
        }
        return currency.code().equals(other.currency.code()) && amount.compareTo(other.amount) == 0;
    }

    /**
     * Display formatting matching gBASIC {@code string(m)}: rounds HALF_EVEN to minor units.
     */
    public String format() {
        return amount.setScale(currency.minorExponent(), RoundingMode.HALF_EVEN).toPlainString();
    }

    /**
     * Full-precision serialization matching gBASIC {@code money.text(m)}: includes all guard digits.
     */
    public String toFullText() {
        return amount.setScale(currency.storageScale(), RoundingMode.UNNECESSARY).toPlainString();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof GbMoney other)) {
            return false;
        }
        return sameValue(other);
    }

    @Override
    public int hashCode() {
        return Objects.hash(currency.code(), amount.stripTrailingZeros());
    }

    @Override
    public String toString() {
        return format();
    }

    private static int countAuthoredFractionDigits(String trimmed) {
        int dot = trimmed.indexOf('.');
        if (dot < 0) {
            return 0;
        }
        int end = trimmed.length();
        for (int i = dot + 1; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (c < '0' || c > '9') {
                end = i;
                break;
            }
        }
        return end - (dot + 1);
    }
}
