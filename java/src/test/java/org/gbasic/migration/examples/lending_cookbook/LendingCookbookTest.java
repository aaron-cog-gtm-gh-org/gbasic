package org.gbasic.migration.examples.lending_cookbook;

import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.event;
import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.loan;
import static org.gbasic.migration.examples.lending_cookbook.Example01ALoan.usd;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint.Missing;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.stdlib.Accounting;
import org.gbasic.migration.stdlib.Lending;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class LendingCookbookTest {
    private static final String FEE_FIRST = "fees_interest_principal";

    static Stream<Arguments> recipes() {
        return Stream.of(
                recipe("01_a_loan", Example01ALoan::main),
                recipe("02_servicing", Example02Servicing::main),
                recipe("03_the_two_bases", Example03TheTwoBases::main),
                recipe("04_the_waterfall", Example04TheWaterfall::main),
                recipe("05_a_payoff_quote", Example05APayoffQuote::main),
                recipe("06_underwriting", Example06Underwriting::main),
                recipe("07_to_the_ledger", Example07ToTheLedger::main));
    }

    private static Arguments recipe(String stem, Consumer<String[]> entryPoint) {
        return Arguments.of(stem, entryPoint);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("recipes")
    void standaloneOutputMatchesTrackedGoldenWithNoWarnings(String stem, Consumer<String[]> entryPoint)
            throws IOException {
        var stderr = new ByteArrayOutputStream();
        var original = System.err;
        try (var capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            GoldenTestSupport.assertStdout("examples/lending_cookbook/" + stem + ".bas", entryPoint);
        } finally {
            System.setErr(original);
        }
        assertEquals(0, stderr.size(), () -> stderr.toString(StandardCharsets.UTF_8));
    }

    @Test
    void l1UsesExactAuthoredRateAndDefaultFrequency() {
        var loan = loan("amortized", FEE_FIRST);
        var rate = (GbNumber) loan.get("rate");
        assertEquals(GbNumber.Kind.DECIMAL, rate.kind());
        assertEquals("0.12", rate.toString());
        assertEquals(GbNumber.Kind.INTEGER, ((GbNumber) loan.get("periods_per_year")).kind());
        assertEquals("12", loan.get("periods_per_year").toString());
        var periodic = Lending.periodRate(loan);
        assertEquals(GbNumber.Kind.INEXACT, periodic.kind());
        assertEquals("0.01", periodic.toString());
    }

    @Test
    void l3W3P3RefusalsHaveNativeCodeAndLocation() {
        assertDiagnostic(2000, 47, 17, "lending.loan needs a basis", Example01ALoan::loanWithoutBasis);
        assertDiagnostic(2000, 208, 13,
                "lending.apply: payment exceeds what is owed by 89899.00 -- an overpayment is a refund, not a negative balance",
                () -> Example04TheWaterfall.applyOverpayment(loan("amortized", FEE_FIRST)));
        assertDiagnostic(2000, 295, 13, "lending.payoff: the date is before the last event",
                () -> Example05APayoffQuote.quoteBeforeLastEvent(loan("daily_simple", FEE_FIRST),
                        List.of(event("2026-02-01", "payment", "888.49"))));
    }

    @Test
    void s1ValidatesRecordArrayAndEventDateBeforeProcessingPayment() {
        var loan = loan("amortized", FEE_FIRST);
        assertDiagnostic(2000, 42, 13, "lending.loan expects a record", () -> Lending.loan(List.of()));
        var badPrincipal = new java.util.LinkedHashMap<>(loan);
        badPrincipal.put("principal", "10000");
        assertDiagnostic(2000, 51, 13, "lending.loan expects the principal as money",
                () -> Lending.loan(badPrincipal));
        assertDiagnostic(2000, 232, 13, "lending.apply expects an array of events",
                () -> Lending.apply(loan, Map.of("kind", "payment"), false));
        assertDiagnostic(1003, 243, 28, "indexing expected array or record but got number",
                () -> Lending.apply(loan, List.of(GbNumber.integer(3)), false));
        for (var row : List.of(Map.of("kind", "payment", "amount", GbNumber.integer(1)),
                Map.of("on", "2026-02-01", "kind", "payment", "amount", GbNumber.integer(1)))) {
            assertDiagnostic(2000, 244, 17, "lending.apply: event 1 needs a date",
                    () -> Lending.apply(loan, List.of(row), false));
        }
        assertDiagnostic(2000, 247, 17,
                "lending.apply: event 2 is dated before the previous one; events must be in order",
                () -> Lending.apply(loan, List.of(event("2026-02-01", "payment", "888.49"),
                        Map.of("on", Example01ALoan.date("2026-01-10"), "kind", "payment",
                                "amount", GbNumber.integer(1))), false));
        assertDiagnostic(1003, 222, 14, "money comparison requires money values",
                () -> Lending.apply(loan, List.of(Map.of("on", Example01ALoan.date("2026-02-01"),
                        "kind", "payment", "amount", "1")), false));
    }

    @Test
    void s2EmptyReplayAndFormattingEdges() {
        var loan = loan("amortized", FEE_FIRST);
        var empty = Lending.apply(loan, List.of(), true);
        assertEquals(usd("10000.00"), empty.get("balance"));
        assertEquals(List.of(), empty.get("history"));
        assertEquals("0.12", empty.get("rate").toString());
        assertFalse(Lending.apply(loan, List.of(), false).containsKey("history"));
        assertEquals("01", Example02Servicing.pad(1));
        assertEquals("10", Example02Servicing.pad(10));
        assertEquals("fee ", Example02Servicing.fill("fee", 4));
        assertEquals("payment", Example02Servicing.fill("payment", 3));
    }

    @Test
    void u1U3MissingAndZeroIncomeAreUnknownRatherThanZero() {
        assertSame(Missing.UNKNOWN, Lending.dti(usd("2000.00"), Missing.NOTHING));
        assertSame(Missing.UNKNOWN, Lending.dti(usd("2000.00"), usd("0.00")));
        assertEquals("unknown", Example06Underwriting.pct(Missing.UNKNOWN));
        var ratio = (GbNumber) Lending.dti(usd("2000.00"), usd("6000.00"));
        assertEquals(GbNumber.Kind.INEXACT, ratio.kind());
        assertEquals("33.33%", Example06Underwriting.pct(ratio));
    }

    @Test
    void g2EntriesAreEmittedBeforePostingAndRetainSignedLines() {
        var chart = Example07ToTheLedger.chart();
        var loan = loan("amortized", FEE_FIRST);
        var empty = Accounting.ledger();
        var entries = Lending.entries(chart, loan, List.of(event("2026-01-10", "fee", "25.00"),
                event("2026-02-01", "payment", "888.49")), Example07ToTheLedger.accounts());
        assertTrue(empty.entries().isEmpty());
        assertEquals(2, entries.size());
        assertEquals("Loan advance", entries.get(0).memo());
        assertEquals(List.of("1200|debit|10000.00", "1000|credit|-10000.00"), lines(entries.get(0)));
        assertEquals("Payment received", entries.get(1).memo());
        assertEquals(List.of("1000|debit|888.49", "1200|credit|-763.49", "4100|credit|-100.00",
                "4200|credit|-25.00"), lines(entries.get(1)));
        var posted = Example07ToTheLedger.postEntries(empty, entries);
        assertEquals(entries, posted.entries());
        assertTrue(empty.entries().isEmpty());
        assertEquals(usd("9236.51"), Accounting.balances(posted, null).get("1200"));
        assertTrue(Accounting.balanceSheet(chart, posted, null).balanced());
    }

    private static List<String> lines(Accounting.Entry entry) {
        return entry.lines().stream().map(line -> line.account() + "|" + line.side() + "|" + line.amount()).toList();
    }

    private static void assertDiagnostic(int code, int line, int column, String message, Executable body) {
        var diagnostic = assertThrows(GbRuntimeException.class, body);
        assertEquals(code, diagnostic.code());
        assertEquals("stdlib/lending.bas", diagnostic.source());
        assertEquals(line, diagnostic.line());
        assertEquals(column, diagnostic.column());
        assertEquals(message, diagnostic.getMessage());
    }
}
