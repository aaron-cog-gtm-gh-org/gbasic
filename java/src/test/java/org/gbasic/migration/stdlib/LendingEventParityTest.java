package org.gbasic.migration.stdlib;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class LendingEventParityTest {
    @TempDir Path cwd;

    static Stream<Arguments> refusals() {
        String unknownCondition = "unknown cannot be used as a condition";
        String moneyComparison = "money comparison requires money values";
        return Stream.of(
                Arguments.of("kind", 254, 13, unknownCondition),
                Arguments.of("missing_amount", 222, 9, unknownCondition),
                Arguments.of("fee_payment", 222, 14, moneyComparison),
                Arguments.of("fee_after_principal", 222, 14, moneyComparison),
                Arguments.of("fee_entries_payment", 222, 14, moneyComparison),
                Arguments.of("fee_payment_text", 182, 25, "arithmetic operator '-' expected number but got string"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("refusals")
    void matchesNativeRefusalFieldsAndProcessStreams(String mode, int line, int column, String message) throws Exception {
        var error = assertThrows(GbRuntimeException.class, () -> Caller.run(mode));
        assertEquals(1003, error.code());
        assertEquals("stdlib/lending.bas", error.source());
        assertEquals(line, error.line());
        assertEquals(column, error.column());
        assertEquals(message, error.getMessage());
        assertCli(mode, 1, "", "runtime error at stdlib/lending.bas:" + line + ":" + column + ": " + message + "\n");
    }

    static Stream<Arguments> successfulCalls() {
        return Stream.of(
                Arguments.of("fee_amount", "string|0.001\n"),
                Arguments.of("fee_history", """
                        string|0.001 + 25.00|0.00
                        10000.00|100.00|0.00|0.00
                        2026-02-01|0.12
                        2026-01-10|fee|10000.00|0.00|0.001|
                        2026-01-10|fee|10000.00|0.00|0.001 + |
                        2026-02-01|fee|10000.00|100.00|0.001 + 25.00|
                        """),
                Arguments.of("fee_payoff", """
                        10000.00|100.00|string|0.001 + 25.00
                        string|10100.000.001 + 25.00|0.00
                        """),
                Arguments.of("fee_entries", """
                        1
                        Loan advance
                        1200|debit|10000.00
                        1000|credit|-10000.00
                        """),
                Arguments.of("fee_unknown", "string|0.001 + 25.00unknown\n"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("successfulCalls")
    void matchesNativeSuccessfulResultsAndProcessStreams(String mode, String stdout) throws Exception {
        assertCli(mode, 0, stdout, "");
    }

    private void assertCli(String mode, int status, String stdout, String stderr) throws Exception {
        Path out = cwd.resolve("stdout");
        Path err = cwd.resolve("stderr");
        String cp = Path.of(Lending.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                + File.pathSeparator + Path.of(Caller.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        var builder = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", cp, Caller.class.getName(), mode)
                .directory(cwd.toFile()).redirectOutput(out.toFile()).redirectError(err.toFile());
        builder.environment().remove("JDK_JAVA_OPTIONS");
        Process process = builder.start();
        process.getOutputStream().close();
        boolean finished = process.waitFor(15, TimeUnit.SECONDS);
        if (!finished) process.destroyForcibly();
        assertTrue(finished, "Java caller did not exit: " + mode);
        assertEquals(status, process.exitValue(), Files.readString(err));
        assertArrayEquals(stdout.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(out), "stdout");
        assertArrayEquals(stderr.getBytes(StandardCharsets.UTF_8), Files.readAllBytes(err), "stderr");
    }

    // Java equivalent of the test-only caller in lending_cases.gbas.
    public static final class Caller {
        private static final GbDateTime JAN = GbDateTime.parseCivil("2026-01-10");
        private static final GbDateTime FEB = GbDateTime.parseCivil("2026-02-01");

        public static void main(String[] args) {
            try {
                run(args[0]);
            } catch (GbRuntimeException error) {
                GbPrint.print(System.err, error.diagnostic());
                System.exit(1);
            }
        }

        static void run(String mode) {
            var loan = Lending.loan(Map.of("principal", usd("10000.00"), "rate", GbNumber.parse("0.12"),
                    "term", GbNumber.integer(12), "opened", GbDateTime.parseCivil("2026-01-01"),
                    "basis", "amortized", "day_count", "actual/365",
                    "waterfall", "fee_after_principal".equals(mode)
                            ? "interest_principal_fees" : "fees_interest_principal"));

            var fees = new ArrayList<>(List.of(
                    event(JAN, "fee", "1"), event(JAN, "fee", " + "), event(FEB, "fee", usd("25.00"))));
            var payment = event(FEB, "payment", usd("888.49"));
            switch (mode) {
                case "kind" -> Lending.apply(loan, List.of(Map.of("on", FEB, "amount", 1)), false);
                case "missing_amount" -> Lending.apply(loan, List.of(Map.of("on", FEB, "kind", "payment")), false);
                case "fee_amount" -> printFees(Lending.apply(loan, List.of(event(FEB, "fee", "1")), false));
                case "fee_unknown" -> {
                    fees.add(Map.of("on", FEB, "kind", "fee"));
                    printFees(Lending.apply(loan, fees, false));
                }
                case "fee_history" -> printHistory(Lending.apply(loan, fees, true));
                case "fee_payoff" -> {
                    var quote = Lending.payoff(loan, fees, FEB);
                    line(quote.get("principal"), quote.get("interest"), type(quote.get("fees")), quote.get("fees"));
                    line(type(quote.get("total")), quote.get("total"), quote.get("per_diem"));
                }
                case "fee_payment", "fee_after_principal", "fee_payment_text" -> {
                    fees.add("fee_payment_text".equals(mode) ? event(FEB, "payment", "888.49") : payment);
                    Lending.apply(loan, fees, false);
                }
                case "fee_entries", "fee_entries_payment" -> {
                    if ("fee_entries_payment".equals(mode)) fees.add(payment);
                    var chart = Accounting.chart(List.of(account("1000", "Cash", "asset"),
                            account("1200", "Loans receivable", "asset"),
                            account("4100", "Interest income", "revenue"), account("4200", "Fee income", "revenue")));
                    var entries = Lending.entries(chart, loan, fees, Map.of("receivable", "1200", "cash", "1000",
                            "interest_income", "4100", "fee_income", "4200"));
                    line(entries.size());
                    for (var entry : entries) {
                        line(entry.memo());
                        for (var row : entry.lines()) line(row.account(), row.side(), row.amount());
                    }
                }
                default -> throw new AssertionError(mode);
            }
        }

        private static void printFees(Map<String, Object> state) {
            line(type(state.get("fees_due")), state.get("fees_due"));
        }

        private static void printHistory(Map<String, Object> state) {
            line(type(state.get("fees_due")), state.get("fees_due"), state.get("paid_fees"));
            line(state.get("balance"), state.get("accrued"), state.get("paid_principal"), state.get("paid_interest"));
            line(state.get("last_accrued_to"), state.get("rate"));
            for (Object row : (List<?>) state.get("history")) {
                var h = (Map<?, ?>) row;
                line(h.get("on"), h.get("kind"), h.get("balance"), h.get("accrued"), h.get("fees_due"), "");
            }
        }

        private static String type(Object value) {
            if (value instanceof String) return "string";
            if (value instanceof Money) return "money";
            throw new AssertionError(value);
        }

        private static void line(Object... fields) {
            GbPrint.print(String.join("|", Stream.of(fields).map(GbPrint::format).toList()));
        }

        private static Map<String, Object> account(String code, String name, String kind) {
            return Map.of("code", code, "name", name, "kind", kind);
        }

        private static Map<String, Object> event(GbDateTime on, String kind, Object amount) {
            return Map.of("on", on, "kind", kind, "amount", amount);
        }

        private static Money usd(String amount) {
            return Money.of("USD", amount);
        }
    }
}
