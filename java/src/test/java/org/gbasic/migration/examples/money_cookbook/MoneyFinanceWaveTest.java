package org.gbasic.migration.examples.money_cookbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoneyFinanceWaveTest {
    private static final String ROOT = "examples/money_cookbook/";

    @Test
    void alV01ComputesPaymentTotalPresentValueAndTerm() throws IOException {
        GoldenTestSupport.assertStdout(ROOT + "06_a_loan.bas", Example06ALoan::main, "ignored");
    }

    @Test
    void amV01ClearsBalanceAndSumsPrincipalAtGuardPrecision() throws IOException {
        GoldenTestSupport.assertStdout(ROOT + "07_amortization.bas", Example07Amortization::main, "ignored");
    }

    @Test
    void amV02PadNeverTruncates() {
        assertEquals("abc  ", Example07Amortization.pad("abc", 5));
        assertEquals("abc", Example07Amortization.pad("abc", 3));
        assertEquals("abc", Example07Amortization.pad("abc", 2));
    }

    @Test
    void iwV01NearTotalLossIsARateButSameSignRefusalIsCaughtOnStdout() throws IOException {
        var bytes = new ByteArrayOutputStream();
        PrintStream previous = System.err;
        try (var stderr = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setErr(stderr);
            GoldenTestSupport.assertStdout(ROOT + "08_is_it_worth_it.bas", Example08IsItWorthIt::main, "ignored");
        } finally {
            System.setErr(previous);
        }
        assertEquals("", bytes.toString(StandardCharsets.UTF_8));
    }

    @Test
    void dpV01CalculatesThreeMethodsAndFullLifeTotal() throws IOException {
        GoldenTestSupport.assertStdout(ROOT + "09_depreciation.bas", Example09Depreciation::main, "ignored");
    }

    @Test
    void dpV02PadNeverTruncates() {
        assertEquals("123 ", Example09Depreciation.pad("123", 4));
        assertEquals("123", Example09Depreciation.pad("123", 3));
        assertEquals("123", Example09Depreciation.pad("123", 2));
    }
}
