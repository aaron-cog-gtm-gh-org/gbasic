package org.gbasic.migration.examples.deposits_cookbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Golden and branch tests for Wave 3 batch {@code wave-3-04-deposits-cookbook} recipes 01–04.
 */
class DepositsCookbookMigrationTest {

    @Test
    void recipe01ASavingsAccountMatchesTrackedGoldenAndEmptyStderr() throws IOException {
        assertEmptyStderr(() -> GoldenTestSupport.assertStdout(
                "examples/deposits_cookbook/01_a_savings_account.bas",
                Example01ASavingsAccount::main));
    }

    @Test
    void recipe01And04YmdHelperFormatsSingleAndDoubleDigitDates() {
        assertEquals("2026-03-05", Example01ASavingsAccount.ymd(GbDateTime.parseCivil("2026-03-05")));
        assertEquals("2026-12-27", Example01ASavingsAccount.ymd(GbDateTime.parseCivil("2026-12-27")));
        assertEquals("2027-01-01", Example04Certificates.ymd(GbDateTime.parseCivil("2027-01-01")));
        assertEquals("2026-10-15", Example04Certificates.ymd(GbDateTime.parseCivil("2026-10-15")));
    }

    @Test
    void recipe02TheBalanceMethodMatchesTrackedGoldenAndEmptyStderr() throws IOException {
        assertEmptyStderr(() -> GoldenTestSupport.assertStdout(
                "examples/deposits_cookbook/02_the_balance_method.bas",
                Example02TheBalanceMethod::main));
    }

    @Test
    void recipe03TieredRatesMatchesTrackedGoldenAndEmptyStderr() throws IOException {
        assertEmptyStderr(() -> GoldenTestSupport.assertStdout(
                "examples/deposits_cookbook/03_tiered_rates.bas",
                Example03TieredRates::main));
    }

    @Test
    void recipe04CertificatesMatchesTrackedGoldenAndEmptyStderr() throws IOException {
        assertEmptyStderr(() -> GoldenTestSupport.assertStdout(
                "examples/deposits_cookbook/04_certificates.bas",
                Example04Certificates::main));
    }

    @FunctionalInterface
    private interface IoRunnable {
        void run() throws IOException;
    }

    private static synchronized void assertEmptyStderr(IoRunnable action) throws IOException {
        ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
        PrintStream prevErr = System.err;
        try (PrintStream capture = new PrintStream(errBytes, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            action.run();
        } finally {
            System.setErr(prevErr);
        }
        assertEquals("", errBytes.toString(StandardCharsets.UTF_8));
    }
}
