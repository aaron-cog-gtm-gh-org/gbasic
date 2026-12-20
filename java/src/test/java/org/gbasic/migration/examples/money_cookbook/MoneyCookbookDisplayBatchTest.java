package org.gbasic.migration.examples.money_cookbook;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.runtime.MoneyExchange;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Golden and branch parity tests for 04_splitting_a_bill.bas and 05_converting_currency.bas. */
class MoneyCookbookDisplayBatchTest {
    @Test
    void splitV01MatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/money_cookbook/04_splitting_a_bill.bas",
                Example04SplittingABill::main);
    }

    @Test
    void splitV02ToV05AllocationBranchesAndRefusals() {
        // Zero-weight slot skipped when distributing remainder minor units.
        Money bill = Money.of("USD", "100.00");
        List<Money> withZero = bill.allocate(0, 1, 1, 1);
        assertEquals(List.of("0.00", "33.34", "33.33", "33.33"),
                withZero.stream().map(Money::toString).toList());

        // Negative amount preserves sign and sums back exactly.
        Money neg = Money.of("USD", "-100.00");
        List<Money> negParts = neg.allocate(3);
        assertEquals(List.of("-33.34", "-33.33", "-33.33"),
                negParts.stream().map(Money::toString).toList());
        assertEquals(neg, negParts.stream().reduce(Money.of("USD", "0.00"), Money::add));

        // Guard-digit fraction rides along on part 0 so sum is exact.
        Money fractional = Money.of("USD", "100.0005");
        List<Money> fracParts = fractional.allocate(3);
        assertEquals("33.340500", fracParts.get(0).text());
        assertEquals("33.330000", fracParts.get(1).text());
        assertEquals(fractional, fracParts.stream().reduce(Money.of("USD", "0.00"), Money::add));

        // Refusal branches from src/eval.c:39961-40013.
        assertThrows(IllegalArgumentException.class, () -> bill.allocate(0));
        assertThrows(IllegalArgumentException.class, () -> bill.allocate(1_000_001));
        assertThrows(IllegalArgumentException.class, () -> bill.allocate(new long[0]));
        assertThrows(IllegalArgumentException.class, () -> bill.allocate(1, -1));
        assertThrows(IllegalArgumentException.class, () -> bill.allocate(0, 0));
        assertThrows(IllegalArgumentException.class, () -> bill.allocate(Long.MAX_VALUE, 1));
    }

    @Test
    void convV01MatchesGolden() throws IOException {
        GoldenTestSupport.assertStdout(
                "examples/money_cookbook/05_converting_currency.bas",
                Example05ConvertingCurrency::main);
    }

    @Test
    void convV02ToV05FxLookupTieBreakMissingAndValidation() {
        GbDateTime jan = GbDateTime.date(LocalDate.of(2026, 1, 1), GbDateTime.Precision.DAY);
        GbDateTime prev = GbDateTime.date(LocalDate.of(2025, 12, 31), GbDateTime.Precision.DAY);

        MoneyExchange fx = new MoneyExchange();
        fx.rate("USD", "EUR", "0.91", jan);
        fx.rate("USD", "EUR", "0.92", jan);
        MoneyExchange.Quote tie = fx.rateOn("USD", "EUR", jan);
        assertEquals("0.92", tie.rate());
        assertEquals(jan, tie.asOf());

        // Scientific-notation and integer rate text rendering.
        fx.rate("USD", "JPY", "1.5e2", jan);
        assertEquals("150", fx.rateOn("USD", "JPY", jan).rate());
        assertEquals("15000", fx.convert(Money.of("USD", "100.00"), "JPY", jan).toString());

        // Missing rate with no reverse direction.
        IllegalStateException noRate = assertThrows(IllegalStateException.class,
                () -> fx.convert(Money.of("GBP", "10.00"), "CHF", jan));
        assertEquals("no GBP to CHF rate known on that date", noRate.getMessage());

        // Date prior to earliest registered rate.
        IllegalStateException tooEarly = assertThrows(IllegalStateException.class,
                () -> fx.convert(Money.of("USD", "10.00"), "EUR", prev));
        assertEquals("no USD to EUR rate known on that date", tooEarly.getMessage());

        // Rate validation errors.
        assertThrows(IllegalArgumentException.class, () -> fx.rate("USD", "USD", "1.0", jan));
        assertThrows(IllegalArgumentException.class, () -> fx.rate("USD", "EUR", "0", jan));
        assertThrows(IllegalArgumentException.class, () -> fx.rate("USD", "EUR", "-1.25", jan));
        assertThrows(NumberFormatException.class, () -> fx.rate("USD", "EUR", "1.2.3", jan));
        assertThrows(NumberFormatException.class, () -> fx.rate("USD", "EUR", "abc", jan));
        assertThrows(NumberFormatException.class, () -> fx.rate("USD", "EUR", "1.2e", jan));
        assertThrows(NumberFormatException.class, () -> fx.rate("USD", "EUR", "1.2x", jan));
    }
}
