package org.gbasic.migration.examples.accounting_cookbook;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Accounting;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountingCookbookTest {
    private static final String SOURCE_DIR = "examples/accounting_cookbook/";

    @Test
    void recipe01V01Golden() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE_DIR + "01_first_entries.bas", Example01FirstEntries::main);
    }

    @Test
    void recipe01V02PostReturnsNewLedgerAndRefusalDoesNotPost() {
        // 01_first_entries.bas:24–47
        var chart = Example01FirstEntries.chart();
        var day = GbDateTime.parseCivil("2026-03-01");
        var empty = Accounting.ledger();
        var seed = Money.of("USD", "5000.00");
        var ledger = Example01FirstEntries.postCapital(empty, chart, day, seed);
        assertTrue(empty.entries().isEmpty());
        assertNull(ledger.closedThrough());
        assertEquals(1, ledger.entries().size());
        assertEquals(List.of(seed, Money.of("USD", "-5000.00")),
                ledger.entries().get(0).lines().stream().map(Accounting.Line::amount).toList());

        assertEquals("accounting.entry does not balance in USD: debits minus credits is 1000.00",
                assertThrows(IllegalArgumentException.class, () -> Accounting.entry(chart, day, "Typo", List.of(
                        Map.of("account", "1000", "debit", seed),
                        Map.of("account", "3000", "credit", Money.of("USD", "4000.00"))))).getMessage());
        assertEquals(1, ledger.entries().size());
    }

    @Test
    void recipe02V01Golden() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE_DIR + "02_a_month_of_business.bas", Example02AMonthOfBusiness::main);
    }

    @Test
    void recipe02V02IncludesEndOfMonthAndOmitsItWithEarlierCutoff() {
        // 02_a_month_of_business.bas:23–31, 43–50, 62–67
        var chart = Example02AMonthOfBusiness.chart();
        var ledger = Example02AMonthOfBusiness.january(chart);
        assertEquals(List.of("Owner capital", "Buy equipment", "Invoice a client", "Pay the rent",
                        "Client pays part", "Supplies on credit", "Pay wages", "Pay the supplier", "Depreciation"),
                ledger.entries().stream().map(Accounting.Entry::memo).toList());
        assertEquals(List.of("01", "03", "05", "10", "15", "18", "22", "25", "31").stream()
                        .map(day -> GbDateTime.parseCivil("2026-01-" + day)).toList(),
                ledger.entries().stream().map(Accounting.Entry::date).toList());

        var start = GbDateTime.parseCivil("2026-01-01");
        var inclusive = Accounting.incomeStatement(chart, ledger, start, GbDateTime.parseCivil("2026-01-31"));
        assertEquals(Money.of("USD", "8100.00"), inclusive.expenses());
        assertEquals(Money.of("USD", "3900.00"), inclusive.net());
        var earlier = Accounting.incomeStatement(chart, ledger, start, GbDateTime.parseCivil("2026-01-30"));
        assertEquals(Money.of("USD", "8000.00"), earlier.expenses());
        assertEquals(Money.of("USD", "4000.00"), earlier.net());
    }

    @Test
    void recipe03V01Golden() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE_DIR + "03_closing_the_year.bas", Example03ClosingTheYear::main);
    }

    @Test
    void recipe03V02CloseTransfersEarningsAndSealsOnlyThroughMonthEnd() {
        // 03_closing_the_year.bas:17–61, 64–69
        var chart = Example03ClosingTheYear.chart();
        var april = Example03ClosingTheYear.april(chart);
        var end = GbDateTime.parseCivil("2026-04-30");
        var closed = Accounting.close(chart, april, end, "3000");
        assertEquals(3, april.entries().size());
        assertNull(april.closedThrough());
        assertEquals(4, closed.entries().size());
        assertEquals(end, closed.closedThrough());

        var before = Accounting.balanceSheet(chart, april, null);
        var after = Accounting.balanceSheet(chart, closed, null);
        assertEquals(Money.of("USD", "5000.00"), before.equity());
        assertEquals(Money.of("USD", "1800.00"), before.earnings());
        assertEquals(Money.of("USD", "6800.00"), after.equity());
        assertEquals(Money.of("USD", "0.00"), after.earnings());
        assertEquals(before.assets(), after.assets());
        assertTrue(after.balanced());

        assertEquals("accounting.close: the period through 2026-04-30 is already closed",
                assertThrows(IllegalArgumentException.class,
                        () -> Accounting.close(chart, closed, end, "3000")).getMessage());
        assertEquals("accounting.post: the period through 2026-04-30 is closed; "
                        + "an entry dated 2026-04-15 cannot be added",
                assertThrows(IllegalArgumentException.class, () -> Example03ClosingTheYear.simple(
                        closed, chart, "15", "Forgotten invoice", "1000", "4000", "500.00")).getMessage());
        assertEquals(4, closed.entries().size());

        var may = Example03ClosingTheYear.postMayFee(chart, closed);
        assertEquals(5, may.entries().size());
        assertEquals(end, may.closedThrough());
        assertEquals(GbDateTime.parseCivil("2026-05-03"), may.entries().get(4).date());
    }

    @Test
    void recipe04V01Golden() throws IOException {
        GoldenTestSupport.assertStdout(SOURCE_DIR + "04_what_gets_refused.bas", Example04WhatGetsRefused::main);
    }

    @Test
    void recipe04V02EachInvalidInputRefusesAndTheControlSucceeds() {
        // 04_what_gets_refused.bas:17–80
        var cash = Map.of("code", "1000", "name", "Cash", "kind", "asset");
        var chart = Accounting.chart(List.of(cash, Map.of("code", "4000", "name", "Fees", "kind", "revenue")));
        var when = GbDateTime.parseCivil("2026-05-01");
        var usd = Money.of("USD", "100.00");
        var debit = Map.of("account", "1000", "debit", usd);
        var credit = Map.of("account", "4000", "credit", usd);

        assertEntryRefusal(chart, when, "Off by forty",
                List.of(debit, Map.of("account", "4000", "credit", Money.of("USD", "60.00"))),
                "does not balance in USD: debits minus credits is 40.00");
        assertEntryRefusal(chart, when, "Typo", List.of(Map.of("account", "1oo0", "debit", usd), credit),
                ": line 1 names account 1oo0, which is not in the chart");
        assertEntryRefusal(chart, when, "Both",
                List.of(Map.of("account", "1000", "debit", usd, "credit", usd), credit),
                ": line 1 has both a debit and a credit");
        assertEntryRefusal(chart, when, "Neither", List.of(Map.of("account", "1000"), credit),
                ": line 1 has neither a debit nor a credit");
        assertEntryRefusal(chart, when, "Mixed",
                List.of(debit, Map.of("account", "4000", "credit", Money.of("EUR", "100.00"))),
                "does not balance in USD: debits minus credits is 100.00");
        assertEquals("accounting.chart: duplicate account code 1000",
                assertThrows(IllegalArgumentException.class, () -> Accounting.chart(List.of(
                        Map.of("code", "1000", "name", "A", "kind", "asset"),
                        Map.of("code", "1000", "name", "B", "kind", "asset")))).getMessage());

        var good = Accounting.entry(chart, when, "Fine", List.of(debit, credit));
        assertEquals(List.of(usd, Money.of("USD", "-100.00")),
                good.lines().stream().map(Accounting.Line::amount).toList());
    }

    private static void assertEntryRefusal(Map<String, Accounting.Account> chart, GbDateTime when, String memo,
                                           List<?> lines, String detail) {
        String separator = detail.startsWith(":") ? "" : " ";
        assertEquals("accounting.entry" + separator + detail,
                assertThrows(IllegalArgumentException.class,
                        () -> Accounting.entry(chart, when, memo, lines)).getMessage());
    }

    @ParameterizedTest
    @ValueSource(classes = {Example01FirstEntries.class, Example02AMonthOfBusiness.class,
            Example03ClosingTheYear.class, Example04WhatGetsRefused.class})
    void nativeStatusAndStderrForV01(Class<?> program, @TempDir Path directory) throws Exception {
        Path java = Path.of(System.getProperty("java.home"), "bin", "java");
        Path classes = Path.of(program.getProtectionDomain().getCodeSource().getLocation().toURI());
        Path stderr = directory.resolve("stderr");
        ProcessBuilder builder = new ProcessBuilder(java.toString(), "-cp", classes.toString(), program.getName())
                .directory(directory.toFile())
                .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                .redirectError(stderr.toFile());
        builder.environment().keySet().removeAll(List.of("JDK_JAVA_OPTIONS", "JAVA_TOOL_OPTIONS", "_JAVA_OPTIONS"));

        Process process = builder.start();
        try {
            assertTrue(process.waitFor(10, TimeUnit.SECONDS), "standalone example did not exit");
            assertEquals(0, process.exitValue());
            assertEquals(0, Files.size(stderr), () -> "unexpected stderr: " + stderr);
        } finally {
            process.destroyForcibly();
        }
    }
}
