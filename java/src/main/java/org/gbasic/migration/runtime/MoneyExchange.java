package org.gbasic.migration.runtime;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Session-scoped dated FX rate table implementing gBASIC money.rate, money.rate_on, and money.convert. */
public final class MoneyExchange {
    public record Quote(String rate, GbDateTime asOf) {}

    private record Entry(String from, String to, long num, int dexp, GbDateTime asOf) {}

    private final List<Entry> entries = new ArrayList<>();

    public void rate(String fromCode, String toCode, String rateText, GbDateTime asOf) {
        Objects.requireNonNull(asOf, "money.rate expects an as-of date");
        Money.Unit from = Money.Unit.iso(fromCode);
        Money.Unit to = Money.Unit.iso(toCode);
        if (from.code().equals(to.code())) {
            throw new IllegalArgumentException("a currency needs no rate against itself");
        }
        ParsedRate parsed = parseRate(rateText);
        if (parsed.num <= 0) {
            throw new IllegalArgumentException("an exchange rate must be positive");
        }
        entries.add(new Entry(from.code(), to.code(), parsed.num, parsed.dexp, asOf));
    }

    public Quote rateOn(String fromCode, String toCode, GbDateTime when) {
        Objects.requireNonNull(when, "money.rate_on expects a date");
        Money.Unit from = Money.Unit.iso(fromCode);
        Money.Unit to = Money.Unit.iso(toCode);
        Entry found = lookupOrThrow(from.code(), to.code(), when);
        return new Quote(renderRate(found.num, found.dexp), found.asOf);
    }

    public Money convert(Money amount, String toCode, GbDateTime when) {
        Objects.requireNonNull(amount, "money.convert expects money");
        Objects.requireNonNull(when, "money.convert expects a date -- a rate is a dated fact");
        Money.Unit to = Money.Unit.iso(toCode);
        if (amount.currency().code().equals(to.code())) {
            return amount;
        }
        Entry found = lookupOrThrow(amount.currency().code(), to.code(), when);
        int scaleFrom = amount.currency().minorDigits() + 4;
        int scaleTo = to.minorDigits() + 4;
        int shift = scaleTo - scaleFrom - found.dexp;

        BigDecimal raw = BigDecimal.valueOf(amount.units())
                .multiply(BigDecimal.valueOf(found.num))
                .scaleByPowerOfTen(shift);
        try {
            long unitsTo = raw.setScale(0, RoundingMode.HALF_EVEN).toBigIntegerExact().longValueExact();
            return new Money(to, unitsTo);
        } catch (ArithmeticException overflow) {
            throw new ArithmeticException("money value is out of range");
        }
    }

    private Entry lookup(String from, String to, GbDateTime when) {
        Entry best = null;
        for (Entry entry : entries) {
            if (!entry.from.equals(from) || !entry.to.equals(to)) {
                continue;
            }
            if (entry.asOf.value().compareTo(when.value()) > 0) {
                continue;
            }
            if (best == null || entry.asOf.value().compareTo(best.asOf.value()) >= 0) {
                best = entry;
            }
        }
        return best;
    }

    private Entry lookupOrThrow(String from, String to, GbDateTime when) {
        Entry found = lookup(from, to, when);
        if (found != null) {
            return found;
        }
        if (lookup(to, from, when) != null) {
            throw new IllegalStateException("no " + from + " to " + to + " rate on that date; a "
                    + to + " to " + from + " rate exists, but inverting it would invent a spread");
        }
        throw new IllegalStateException("no " + from + " to " + to + " rate known on that date");
    }

    private record ParsedRate(long num, int dexp) {}

    private static ParsedRate parseRate(String text) {
        Objects.requireNonNull(text, "money.rate expects the rate as decimal text");
        int i = 0;
        int len = text.length();
        while (i < len && (text.charAt(i) == ' ' || text.charAt(i) == '\t')) {
            i++;
        }
        boolean negative = false;
        if (i < len && (text.charAt(i) == '+' || text.charAt(i) == '-')) {
            negative = text.charAt(i) == '-';
            i++;
        }
        long mag = 0;
        int frac = 0;
        boolean after = false;
        boolean seen = false;
        for (; i < len; i++) {
            char ch = text.charAt(i);
            if (ch == '.') {
                if (after) {
                    throw new NumberFormatException("an exchange rate has one decimal point");
                }
                after = true;
                continue;
            }
            if (ch < '0' || ch > '9') {
                break;
            }
            seen = true;
            if (mag > (Long.MAX_VALUE - 9) / 10L) {
                throw new NumberFormatException("exchange rate has too many digits");
            }
            mag = mag * 10L + (ch - '0');
            if (after) {
                frac++;
            }
        }
        if (!seen) {
            throw new NumberFormatException("an exchange rate must be a decimal number");
        }
        int exponent = 0;
        if (i < len && (text.charAt(i) == 'e' || text.charAt(i) == 'E')) {
            i++;
            int es = 1;
            if (i < len && (text.charAt(i) == '+' || text.charAt(i) == '-')) {
                es = text.charAt(i) == '-' ? -1 : 1;
                i++;
            }
            if (i >= len || text.charAt(i) < '0' || text.charAt(i) > '9') {
                throw new NumberFormatException("malformed exponent in exchange rate");
            }
            int e = 0;
            for (; i < len && text.charAt(i) >= '0' && text.charAt(i) <= '9'; i++) {
                if (e < 1000) {
                    e = e * 10 + (text.charAt(i) - '0');
                }
            }
            exponent = es * e;
        }
        while (i < len && (text.charAt(i) == ' ' || text.charAt(i) == '\t')) {
            i++;
        }
        if (i != len) {
            throw new NumberFormatException("trailing characters in exchange rate");
        }
        return new ParsedRate(negative ? -mag : mag, frac - exponent);
    }

    private static String renderRate(long num, int dexp) {
        boolean negative = num < 0;
        BigInteger mag = BigInteger.valueOf(num).abs();
        if (dexp <= 0) {
            BigInteger scaled = mag.multiply(BigInteger.TEN.pow(-dexp));
            return (negative ? "-" : "") + scaled;
        }
        BigInteger div = BigInteger.TEN.pow(dexp);
        BigInteger[] qr = mag.divideAndRemainder(div);
        String frac = qr[1].toString();
        String padded = "0".repeat(Math.max(0, dexp - frac.length())) + frac;
        return (negative ? "-" : "") + qr[0] + "." + padded;
    }
}
