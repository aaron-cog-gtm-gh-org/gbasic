package com.citi.cosmos.gbasic.runtime;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Dated FX rate table matching gBASIC {@code money.rate}, {@code money.rate_on}, and
 * {@code money.convert} (src/eval.c:40072-40242).
 */
public final class FxRateTable {

    public record RateEntry(String from, String to, BigDecimal rate, String rateText, LocalDate asOf) {}

    private final MoneyRegistry registry;
    private final List<RateEntry> rates = new ArrayList<>();

    public FxRateTable(MoneyRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry");
    }

    public boolean registerRate(String fromCode, String toCode, String rateText, LocalDate asOf) {
        CurrencySpec from = registry.require(fromCode, "no such currency in money.rate (first argument)");
        CurrencySpec to = registry.require(toCode, "no such currency in money.rate (second argument)");
        Objects.requireNonNull(asOf, "money.rate expects an as-of date");
        if (from.code().equals(to.code())) {
            throw new GbMoneyException("a currency needs no rate against itself");
        }
        if (rateText == null || rateText.isBlank()) {
            throw new GbMoneyException("money.rate expects the rate as decimal text");
        }
        BigDecimal parsed;
        try {
            parsed = new BigDecimal(rateText.trim());
        } catch (NumberFormatException ex) {
            throw new GbMoneyException("invalid exchange rate");
        }
        if (parsed.compareTo(BigDecimal.ZERO) <= 0) {
            throw new GbMoneyException("an exchange rate must be positive");
        }
        rates.add(new RateEntry(from.code(), to.code(), parsed, canonicalRateText(parsed), asOf));
        return true;
    }

    public RateEntry rateOn(String fromCode, String toCode, LocalDate asOf) {
        CurrencySpec from = registry.require(fromCode, "no such currency in money.rate_on (first argument)");
        CurrencySpec to = registry.require(toCode, "no such currency in money.rate_on (second argument)");
        Objects.requireNonNull(asOf, "money.rate_on expects a date");
        if (from.code().equals(to.code())) {
            return new RateEntry(from.code(), to.code(), BigDecimal.ONE, "1", asOf);
        }
        return lookupOrThrow(from.code(), to.code(), asOf);
    }

    public GbMoney convert(GbMoney amount, String toCode, LocalDate asOf) {
        Objects.requireNonNull(amount, "money.convert expects money");
        CurrencySpec to = registry.require(toCode, "money.convert expects a target currency code");
        Objects.requireNonNull(asOf, "money.convert expects a date -- a rate is a dated fact");
        if (amount.currency().code().equals(to.code())) {
            return amount;
        }
        RateEntry entry = lookupOrThrow(amount.currency().code(), to.code(), asOf);
        BigDecimal converted = amount.amount()
                .multiply(entry.rate())
                .setScale(to.storageScale(), RoundingMode.HALF_EVEN);
        return GbMoney.fromComputed(to, converted);
    }

    private RateEntry lookup(String fromCode, String toCode, LocalDate asOf) {
        RateEntry best = null;
        for (RateEntry r : rates) {
            if (r.from().equals(fromCode) && r.to().equals(toCode) && !r.asOf().isAfter(asOf)) {
                if (best == null || !r.asOf().isBefore(best.asOf())) {
                    best = r;
                }
            }
        }
        return best;
    }

    private RateEntry lookupOrThrow(String fromCode, String toCode, LocalDate asOf) {
        RateEntry found = lookup(fromCode, toCode, asOf);
        if (found != null) {
            return found;
        }
        if (lookup(toCode, fromCode, asOf) != null) {
            throw new GbMoneyException(
                    "no " + fromCode + " to " + toCode
                            + " rate on that date; a " + toCode + " to " + fromCode
                            + " rate exists, but inverting it would invent a spread");
        }
        throw new GbMoneyException("no " + fromCode + " to " + toCode + " rate known on that date");
    }

    private static String canonicalRateText(BigDecimal value) {
        BigDecimal stripped = value.stripTrailingZeros();
        if (stripped.scale() < 0) {
            stripped = stripped.setScale(0, RoundingMode.UNNECESSARY);
        }
        return stripped.toPlainString();
    }
}
