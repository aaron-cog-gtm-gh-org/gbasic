package com.citi.cosmos.gbasic.money;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.citi.cosmos.gbasic.runtime.FxRateTable;
import com.citi.cosmos.gbasic.runtime.GbFormat;
import com.citi.cosmos.gbasic.runtime.GbMoney;
import com.citi.cosmos.gbasic.runtime.GbMoneyException;
import com.citi.cosmos.gbasic.runtime.MoneyRegistry;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

/**
 * Source-derived unit and golden-file regression tests for {@link ConvertingCurrencyProgram},
 * tracing every Test Vector (TV-01..TV-17) and Rule ID (05CC-R01..R15) in
 * {@code docs/specs/05_converting_currency.md}.
 */
class ConvertingCurrencyProgramTest {

    private static final LocalDate JAN = LocalDate.of(2026, 1, 1);
    private static final LocalDate MAR = LocalDate.of(2026, 3, 1);
    private static final LocalDate JUN = LocalDate.of(2026, 6, 1);
    private static final LocalDate DEC = LocalDate.of(2026, 12, 1);

    private static FxRateTable seededTable(MoneyRegistry registry) {
        FxRateTable fx = new FxRateTable(registry);
        fx.registerRate("USD", "EUR", "0.92", JAN);
        fx.registerRate("USD", "EUR", "0.95", JUN);
        fx.registerRate("USD", "JPY", "151.25", JAN);
        return fx;
    }

    private static Path resolveGoldenFile() {
        Path fromJavaDir = Path.of("..", "examples", "money_cookbook", "05_converting_currency.out");
        if (Files.exists(fromJavaDir)) {
            return fromJavaDir;
        }
        return Path.of("examples", "money_cookbook", "05_converting_currency.out");
    }

    /** TV-01 (05CC-R01..R15): byte-exact golden-file regression against 05_converting_currency.out. */
    @Test
    void tv01_goldenFileMatchesByteForByte() throws IOException {
        Path goldenPath = resolveGoldenFile();
        assertTrue(Files.exists(goldenPath), "Golden file must exist at " + goldenPath.toAbsolutePath());
        String expected = Files.readString(goldenPath, StandardCharsets.UTF_8);

        ConvertingCurrencyProgram program = new ConvertingCurrencyProgram();
        assertEquals(expected, program.execute());

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (PrintStream ps = new PrintStream(baos, true, StandardCharsets.UTF_8)) {
            program.run(ps);
        }
        assertEquals(expected, baos.toString(StandardCharsets.UTF_8));
    }

    /** TV-02 (05CC-R01, 05CC-R02): repeated executions are isolated with no shared mutable state. */
    @Test
    void tv02_repeatedExecutionsAreIsolatedAndDeterministic() {
        ConvertingCurrencyProgram program = new ConvertingCurrencyProgram();
        String first = program.execute();
        String second = program.execute();
        assertEquals(first, second);
    }

    /** TV-03 (05CC-R03..R05): dated FX rate registration returns true and preserves independent quotes. */
    @Test
    void tv03_registerDatedFxRatesSucceeds() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = new FxRateTable(reg);
        assertTrue(fx.registerRate("USD", "EUR", "0.92", JAN));
        assertTrue(fx.registerRate("USD", "EUR", "0.95", JUN));
        assertTrue(fx.registerRate("USD", "JPY", "151.25", JAN));

        assertEquals("0.92", fx.rateOn("USD", "EUR", JAN).rateText());
        assertEquals("0.95", fx.rateOn("USD", "EUR", JUN).rateText());
        assertEquals("151.25", fx.rateOn("USD", "JPY", JAN).rateText());
    }

    /** TV-04 (05CC-R06): exact USD text construction stores 6 decimal places (minorExponent 2 + 4 guard digits). */
    @Test
    void tv04_usdMoneyConstructionIsExactAtStorageScale() {
        MoneyRegistry reg = new MoneyRegistry();
        GbMoney u = GbMoney.fromText(reg.get("USD"), "1000.00");
        assertEquals("USD", u.currency().code());
        assertEquals(new BigDecimal("1000.000000"), u.amount());
        assertEquals(1_000_000_000L, u.scaledUnits());
        assertEquals("1000.00", u.format());
    }

    /** TV-05 (05CC-R07): March conversion applies January's effective-on-or-before rate (0.92). */
    @Test
    void tv05_marchConversionUsesJanuaryRate() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = seededTable(reg);
        GbMoney u = GbMoney.fromText(reg.get("USD"), "1000.00");

        GbMoney eur = fx.convert(u, "EUR", MAR);
        assertEquals("EUR", eur.currency().code());
        assertEquals(new BigDecimal("920.000000"), eur.amount());
        assertEquals("920.00", eur.format());
    }

    /** TV-06 (05CC-R08): December conversion applies June's superseding rate (0.95). */
    @Test
    void tv06_decemberConversionUsesJuneRate() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = seededTable(reg);
        GbMoney u = GbMoney.fromText(reg.get("USD"), "1000.00");

        GbMoney eur = fx.convert(u, "EUR", DEC);
        assertEquals("EUR", eur.currency().code());
        assertEquals(new BigDecimal("950.000000"), eur.amount());
        assertEquals("950.00", eur.format());
    }

    /** TV-07 (05CC-R09): cross-exponent USD (exp 2) to JPY (exp 0) conversion in one exact operation. */
    @Test
    void tv07_crossExponentUsdToJpyConversion() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = seededTable(reg);
        GbMoney u = GbMoney.fromText(reg.get("USD"), "1000.00");

        GbMoney jpy = fx.convert(u, "JPY", JAN);
        assertEquals("JPY", jpy.currency().code());
        assertEquals(0, jpy.currency().minorExponent());
        assertEquals(4, jpy.currency().storageScale());
        assertEquals(new BigDecimal("151250.0000"), jpy.amount());
        assertEquals("151250", jpy.format());
    }

    /** TV-08 (05CC-R10, 05CC-R12): blank separator lines appear at 1-based lines 4, 6, and 8. */
    @Test
    void tv08_blankSeparatorLinesMatchLayout() {
        String[] lines = new ConvertingCurrencyProgram().execute().split("\n", -1);
        assertEquals(10, lines.length); // 9 lines + trailing empty segment after final LF
        assertEquals("", lines[3]);
        assertEquals("", lines[5]);
        assertEquals("", lines[7]);
        assertEquals("", lines[9]);
    }

    /** TV-09 (05CC-R11): money.rate_on reports both the effective rate text and its as-of date. */
    @Test
    void tv09_rateOnReportsEffectiveRateAndDate() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = seededTable(reg);

        FxRateTable.RateEntry r = fx.rateOn("USD", "EUR", MAR);
        assertEquals("0.92", r.rateText());
        assertEquals(JAN, r.asOf());
        assertEquals("March used rate 0.92 dated 2026-01-01",
                "March used rate " + r.rateText() + " dated " + GbFormat.formatDate(r.asOf()));
    }

    /** TV-10 (05CC-R13, 05CC-R14): EUR->USD conversion refuses inversion with exact spread diagnostic. */
    @Test
    void tv10_antiInversionRefusalAndErrorTrapRecovery() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = seededTable(reg);
        GbMoney e = GbMoney.fromText(reg.get("EUR"), "500.00");

        GbMoneyException ex = assertThrows(GbMoneyException.class, () -> fx.convert(e, "USD", JUN));
        assertEquals(
                "no EUR to USD rate on that date; a USD to EUR rate exists, but inverting it would invent a spread",
                ex.getMessage());

        String output = new ConvertingCurrencyProgram().execute();
        assertTrue(output.contains(
                "the other way: no EUR to USD rate on that date; a USD to EUR rate exists, "
                        + "but inverting it would invent a spread\n"));
        assertTrue(output.endsWith("USD to USD:    1000.00\n"));
    }

    /** TV-11 (05CC-R15): same-currency USD->USD conversion succeeds without any registered rate. */
    @Test
    void tv11_sameCurrencyIdentityPassthroughNeedsNoRate() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = seededTable(reg);
        GbMoney u = GbMoney.fromText(reg.get("USD"), "1000.00");

        GbMoney same = fx.convert(u, "USD", JUN);
        assertEquals(u, same);
        assertEquals("1000.00", same.format());
    }

    /** TV-12 (05CC-R07, 05CC-R08): exact effective-date boundary (2026-06-01) selects June's rate. */
    @Test
    void tv12_exactEffectiveDateBoundarySelectsNewRate() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = seededTable(reg);
        GbMoney u = GbMoney.fromText(reg.get("USD"), "1000.00");

        FxRateTable.RateEntry entry = fx.rateOn("USD", "EUR", JUN);
        assertEquals("0.95", entry.rateText());
        assertEquals(JUN, entry.asOf());
        assertEquals("950.00", fx.convert(u, "EUR", JUN).format());
    }

    /** TV-13 (05CC-R07, 05CC-R11): querying strictly before earliest registered rate throws known-date error. */
    @Test
    void tv13_dateBeforeEarliestRateThrows() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = seededTable(reg);
        GbMoney u = GbMoney.fromText(reg.get("USD"), "1000.00");

        GbMoneyException ex = assertThrows(
                GbMoneyException.class, () -> fx.convert(u, "EUR", LocalDate.of(2025, 12, 31)));
        assertEquals("no USD to EUR rate known on that date", ex.getMessage());
    }

    /** TV-14 (05CC-R03, 05CC-R04): duplicate effective-date registration breaks ties in favor of latest entry. */
    @Test
    void tv14_sameDateCorrectionTakesMostRecentRegistration() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = new FxRateTable(reg);
        fx.registerRate("USD", "EUR", "0.92", JAN);
        fx.registerRate("USD", "EUR", "0.93", JAN);

        FxRateTable.RateEntry r = fx.rateOn("USD", "EUR", JAN);
        assertEquals("0.93", r.rateText());
        assertEquals(JAN, r.asOf());
    }

    /** TV-15 (05CC-R13): missing pair with no reverse quote throws generic missing-rate error. */
    @Test
    void tv15_unknownPairWithoutReverseRateThrowsGenericMessage() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = seededTable(reg);
        GbMoney u = GbMoney.fromText(reg.get("USD"), "1000.00");

        GbMoneyException ex = assertThrows(GbMoneyException.class, () -> fx.convert(u, "GBP", JUN));
        assertEquals("no USD to GBP rate known on that date", ex.getMessage());
    }

    /** TV-16 (05CC-R03): registering self-rate or non-positive rate is rejected. */
    @Test
    void tv16_selfRateAndNonPositiveRatesAreRejected() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = new FxRateTable(reg);

        GbMoneyException selfEx = assertThrows(
                GbMoneyException.class, () -> fx.registerRate("USD", "USD", "1.0", JAN));
        assertEquals("a currency needs no rate against itself", selfEx.getMessage());

        GbMoneyException zeroEx = assertThrows(
                GbMoneyException.class, () -> fx.registerRate("USD", "EUR", "0", JAN));
        assertEquals("an exchange rate must be positive", zeroEx.getMessage());

        GbMoneyException negEx = assertThrows(
                GbMoneyException.class, () -> fx.registerRate("USD", "EUR", "-0.92", JAN));
        assertEquals("an exchange rate must be positive", negEx.getMessage());
    }

    /** TV-17 (05CC-R09): cross-exponent conversion rounds display HALF_EVEN to target minorExponent. */
    @Test
    void tv17_crossExponentHalfEvenRounding() {
        MoneyRegistry reg = new MoneyRegistry();
        FxRateTable fx = new FxRateTable(reg);
        fx.registerRate("USD", "JPY", "151.5", JAN);
        fx.registerRate("USD", "JPY", "152.5", MAR);

        GbMoney oneUsd = GbMoney.fromText(reg.get("USD"), "1.00");
        GbMoney oddHalf = fx.convert(oneUsd, "JPY", JAN);
        assertEquals(new BigDecimal("151.5000"), oddHalf.amount());
        assertEquals("152", oddHalf.format());

        GbMoney evenHalf = fx.convert(oneUsd, "JPY", MAR);
        assertEquals(new BigDecimal("152.5000"), evenHalf.amount());
        assertEquals("152", evenHalf.format());
    }

    /** Main entry point writes exact golden output to System.out without extra trailing newline. */
    @Test
    void mainWritesExactGoldenToStdout() throws IOException {
        String expected = Files.readString(resolveGoldenFile(), StandardCharsets.UTF_8);
        PrintStream originalOut = System.out;
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(baos, true, StandardCharsets.UTF_8));
            ConvertingCurrencyProgram.main(new String[0]);
        } finally {
            System.setOut(originalOut);
        }
        assertEquals(expected, baos.toString(StandardCharsets.UTF_8));
    }
}
