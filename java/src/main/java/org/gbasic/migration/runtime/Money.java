package org.gbasic.migration.runtime;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Currency;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/** Checked fixed point: four guard digits beyond the declared minor unit. */
public record Money(Unit currency, long units) implements Comparable<Money> {
    private static final Pattern AMOUNT = Pattern.compile("[+-]?(?:[0-9]+(?:\\.[0-9]*)?|\\.[0-9]+)");
    private static final RoundingMode ROUND = RoundingMode.HALF_EVEN;

    public Money {
        Objects.requireNonNull(currency);
    }

    public record Unit(String code, int minorDigits) {
        public Unit {
            if (!code.matches("[A-Z]{2,6}") || minorDigits < 0 || minorDigits > 8) {
                throw new IllegalArgumentException("Invalid currency code or exponent");
            }
        }

        public static Unit iso(String code) {
            return new Unit(code, Currency.getInstance(code).getDefaultFractionDigits());
        }
    }

    public static Money of(String code, String text) {
        return of(Unit.iso(code), text);
    }

    public static Money of(Unit currency, String text) {
        String decimal = text.strip();
        if (!AMOUNT.matcher(decimal).matches()) {
            throw new NumberFormatException("Expected decimal money text: " + text);
        }
        BigDecimal amount = new BigDecimal(decimal);
        int scale = currency.minorDigits() + 4;
        if (amount.stripTrailingZeros().scale() > scale) {
            throw new ArithmeticException(currency.code()
                    + ": money text has more decimal places than the currency can store ("
                    + currency.code() + " stores " + scale + ")");
        }
        return quantize(currency, amount);
    }

    public static Money of(Unit currency, GbNumber value) {
        BigDecimal decimal = value.kind() == GbNumber.Kind.INEXACT
                ? finiteDecimal(value) : value.exactValue();
        return quantize(currency, decimal);
    }

    private static Money quantize(Unit currency, BigDecimal amount) {
        try {
            long units = amount.setScale(currency.minorDigits() + 4, ROUND).unscaledValue().longValueExact();
            return new Money(currency, units);
        } catch (ArithmeticException overflow) {
            throw new ArithmeticException("money value is out of range");
        }
    }

    public BigDecimal amount() {
        return BigDecimal.valueOf(units, currency.minorDigits() + 4);
    }

    public Money add(Money right) {
        sameCurrency(right, "add");
        return quantize(currency, amount().add(right.amount()));
    }

    public Money subtract(Money right) {
        sameCurrency(right, "subtract");
        return quantize(currency, amount().subtract(right.amount()));
    }

    public Money multiply(GbNumber scalar) {
        return quantize(currency, amount().multiply(scaleFactor(scalar)));
    }

    public Money divide(GbNumber scalar) {
        BigDecimal divisor = scaleFactor(scalar);
        if (divisor.signum() == 0) {
            throw new ArithmeticException("division by zero");
        }
        return quantize(currency, amount().divide(divisor, currency.minorDigits() + 4, ROUND));
    }

    /** Splits this amount into {@code parts} payable minor-unit shares summing back to the original. */
    public List<Money> allocate(int parts) {
        if (parts < 1 || parts > 1_000_000) {
            throw new IllegalArgumentException("money.allocate expects a whole part count of 1 or more");
        }
        long[] weights = new long[parts];
        Arrays.fill(weights, 1L);
        return allocate(weights);
    }

    /** Splits this amount proportionally across whole non-negative weights, distributing remainder minor units in order. */
    public List<Money> allocate(long... weights) {
        if (weights == null || weights.length == 0) {
            throw new IllegalArgumentException("money.allocate needs at least one weight");
        }
        long totalWeight = 0;
        for (long w : weights) {
            if (w < 0) {
                throw new IllegalArgumentException("money.allocate weights must be whole numbers of 0 or more");
            }
            try {
                totalWeight = Math.addExact(totalWeight, w);
            } catch (ArithmeticException overflow) {
                throw new IllegalArgumentException("money.allocate weights are too large");
            }
        }
        if (totalWeight <= 0) {
            throw new IllegalArgumentException("money.allocate weights must not all be zero");
        }

        long guard = 10_000L;
        long minor = units / guard;
        long frac = units % guard;
        boolean negative = minor < 0 || (minor == 0 && frac < 0);
        BigInteger mag = BigInteger.valueOf(minor).abs();
        BigInteger totalW = BigInteger.valueOf(totalWeight);

        long[] shares = new long[weights.length];
        BigInteger assigned = BigInteger.ZERO;
        for (int i = 0; i < weights.length; i++) {
            BigInteger share = mag.multiply(BigInteger.valueOf(weights[i])).divide(totalW);
            shares[i] = share.longValueExact();
            assigned = assigned.add(share);
        }
        long remainder = mag.subtract(assigned).longValueExact();
        for (int i = 0; i < weights.length && remainder > 0; i++) {
            if (weights[i] == 0) {
                continue;
            }
            shares[i]++;
            remainder--;
        }

        List<Money> result = new ArrayList<>(weights.length);
        for (int i = 0; i < weights.length; i++) {
            long partUnits;
            try {
                partUnits = Math.multiplyExact(shares[i], guard);
            } catch (ArithmeticException overflow) {
                throw new ArithmeticException("money value is out of range");
            }
            if (negative) {
                partUnits = -partUnits;
            }
            if (i == 0) {
                partUnits += frac;
            }
            result.add(new Money(currency, partUnits));
        }
        return result;
    }

    private static BigDecimal scaleFactor(GbNumber scalar) {
        BigDecimal factor = scalar.kind() == GbNumber.Kind.INEXACT
                ? finiteDecimal(scalar)
                : scalar.exactValue();
        while (factor.scale() > 18 && factor.signum() != 0) {
            factor = factor.setScale(factor.scale() - 1, RoundingMode.HALF_UP);
        }
        try {
            factor.setScale(Math.max(0, factor.scale())).unscaledValue().longValueExact();
        } catch (ArithmeticException overflow) {
            throw new ArithmeticException("money value is out of range");
        }
        return factor;
    }

    private static BigDecimal finiteDecimal(GbNumber value) {
        if (!Double.isFinite(value.doubleValue())) {
            throw new ArithmeticException("Expected a finite money scalar");
        }
        return new BigDecimal(GbPrint.formatDouble(value.doubleValue()));
    }

    @Override
    public int compareTo(Money right) {
        sameCurrency(right, "order");
        return Long.compare(units, right.units);
    }

    private void sameCurrency(Money right, String op) {
        if (!currency.equals(right.currency)) {
            throw new IllegalArgumentException("cannot " + op + " money in different currencies ("
                    + currency.code() + " and " + right.currency.code() + ")");
        }
    }

    public String text() {
        return amount().toPlainString();
    }

    public String text(int places) {
        if (places < 0 || places > 18) {
            throw new IllegalArgumentException("Expected decimal places from 0 to 18");
        }
        return amount().setScale(places, ROUND).toPlainString();
    }

    @Override
    public String toString() {
        return text(currency.minorDigits());
    }
}
