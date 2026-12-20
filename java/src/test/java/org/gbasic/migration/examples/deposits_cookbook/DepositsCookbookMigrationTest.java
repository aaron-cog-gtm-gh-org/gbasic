package org.gbasic.migration.examples.deposits_cookbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Deposits;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

    @Test
    void depositsApplyEventKindByAmountMatrixMatchesNative66Cases() {
        GbDateTime d0 = GbDateTime.parseCivil("2026-01-01");
        GbDateTime d1 = GbDateTime.parseCivil("2026-01-10");
        GbDateTime d2 = GbDateTime.parseCivil("2026-01-31");
        Money m1000 = Money.of("USD", "1000.00");
        Money m10 = Money.of("USD", "10.00");
        Money m50 = Money.of("USD", "50.00");
        Money m20000 = Money.of("USD", "20000.00");
        Money eur50 = Money.of("EUR", "50.00");

        Map<String, Object> spec = new LinkedHashMap<>();
        spec.put("opened", d0);
        spec.put("balance", m1000);
        spec.put("rate", GbNumber.parse("0.05"));
        spec.put("day_count", "actual/365");
        spec.put("balance_method", "daily");
        spec.put("crediting", GbNumber.integer(30));
        Map<String, Object> acct = Deposits.account(spec);

        record Named(String name, boolean present, Object value) {}
        List<Named> kinds = List.of(
                new Named("deposit", true, "deposit"),
                new Named("withdrawal", true, "withdrawal"),
                new Named("other_str", true, "fee"),
                new Named("missing", false, null),
                new Named("unknown", true, UNKNOWN),
                new Named("nothing", true, NOTHING),
                new Named("money", true, m10),
                new Named("number", true, GbNumber.integer(42)));
        List<Named> amounts = List.of(
                new Named("money_ok", true, m50),
                new Named("money_big", true, m20000),
                new Named("missing", false, null),
                new Named("unknown", true, UNKNOWN),
                new Named("nothing", true, NOTHING),
                new Named("number", true, GbNumber.integer(50)),
                new Named("string", true, "50"),
                new Named("boolean", true, Boolean.TRUE));

        for (Named k : kinds) {
            for (Named a : amounts) {
                Map<String, Object> ev = new LinkedHashMap<>();
                ev.put("on", d1);
                if (k.present()) {
                    ev.put("kind", k.value());
                }
                if (a.present()) {
                    ev.put("amount", a.value());
                }
                switch (k.name()) {
                    case "deposit" -> {
                        switch (a.name()) {
                            case "money_ok" -> assertEquals("1054.25",
                                    GbPrint.format(Deposits.apply(acct, List.of(ev), d2).get("balance")));
                            case "money_big" -> assertEquals("21061.64",
                                    GbPrint.format(Deposits.apply(acct, List.of(ev), d2).get("balance")));
                            case "missing", "unknown", "string" -> assertApplyErr(
                                    acct, ev, d2, 2000, "stdlib/finance.bas", 407, 13,
                                    "finance.accrue expects a money balance");
                            case "nothing" -> assertApplyErr(
                                    acct, ev, d2, 1003, "stdlib/deposits.bas", 105, 28,
                                    "cannot use '+' between money and nothing");
                            case "number" -> assertApplyErr(
                                    acct, ev, d2, 1003, "stdlib/deposits.bas", 105, 28,
                                    "cannot use '+' between money and a plain number; money needs a currency -- write {USD}\"0.00\" rather than 0");
                            case "boolean" -> assertApplyErr(
                                    acct, ev, d2, 1003, "stdlib/deposits.bas", 105, 28,
                                    "cannot use '+' between money and boolean");
                            default -> throw new AssertionError(a.name());
                        }
                    }
                    case "withdrawal" -> {
                        switch (a.name()) {
                            case "money_ok" -> assertEquals("953.97",
                                    GbPrint.format(Deposits.apply(acct, List.of(ev), d2).get("balance")));
                            case "money_big" -> assertApplyErr(
                                    acct, ev, d2, 2000, "stdlib/deposits.bas", 109, 17,
                                    "deposits: a withdrawal of 20000.00 exceeds the balance of 1000.00");
                            case "missing", "unknown" -> assertApplyErr(
                                    acct, ev, d2, 1003, "stdlib/deposits.bas", 108, 13,
                                    "unknown cannot be used as a condition");
                            case "nothing", "number", "string", "boolean" -> assertApplyErr(
                                    acct, ev, d2, 1003, "stdlib/deposits.bas", 108, 28,
                                    "money comparison requires money values");
                            default -> throw new AssertionError(a.name());
                        }
                    }
                    case "missing", "unknown" -> assertApplyErr(
                            acct, ev, d2, 1003, "stdlib/deposits.bas", 104, 9,
                            "unknown cannot be used as a condition");
                    case "money" -> assertApplyErr(
                            acct, ev, d2, 1003, "stdlib/deposits.bas", 104, 17,
                            "money comparison requires money values");
                    case "other_str" -> assertApplyErr(
                            acct, ev, d2, 2000, "stdlib/deposits.bas", 114, 9,
                            "deposits: unknown event kind fee -- use deposit or withdrawal");
                    case "nothing" -> assertApplyErr(
                            acct, ev, d2, 2000, "stdlib/deposits.bas", 114, 9,
                            "deposits: unknown event kind nothing -- use deposit or withdrawal");
                    case "number" -> assertApplyErr(
                            acct, ev, d2, 2000, "stdlib/deposits.bas", 114, 9,
                            "deposits: unknown event kind 42 -- use deposit or withdrawal");
                    default -> throw new AssertionError(k.name());
                }
            }
        }

        // Currency mismatch on deposit (+) and withdrawal (>)
        assertApplyErr(acct, Map.of("on", d1, "kind", "deposit", "amount", eur50), d2,
                1003, "stdlib/deposits.bas", 105, 28,
                "cannot add money in different currencies (USD and EUR)");
        assertApplyErr(acct, Map.of("on", d1, "kind", "withdrawal", "amount", eur50), d2,
                1003, "stdlib/deposits.bas", 108, 28,
                "cannot order money in different currencies (EUR and USD)");
    }

    private static void assertApplyErr(
            Map<String, Object> acct,
            Map<String, Object> ev,
            GbDateTime through,
            int code,
            String source,
            int line,
            int col,
            String message) {
        GbRuntimeException ex = assertThrows(
                GbRuntimeException.class, () -> Deposits.apply(acct, List.of(ev), through));
        assertEquals(code, ex.code());
        assertEquals(source, ex.source());
        assertEquals(line, ex.line());
        assertEquals(col, ex.column());
        assertEquals(message, ex.getMessage());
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
