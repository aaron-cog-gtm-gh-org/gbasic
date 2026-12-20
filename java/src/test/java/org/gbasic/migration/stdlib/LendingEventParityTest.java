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

    private record Diagnostic(int code, int line, int column, String message) {}

    private enum Amount {
        MISSING(null, "unknown|unknown"),
        NOTHING(GbPrint.Missing.NOTHING, "nothing|nothing"),
        UNKNOWN(GbPrint.Missing.UNKNOWN, "unknown|unknown"),
        STRING("1", "string|1"),
        INTEGER(GbNumber.integer(1), "number|1"),
        DECIMAL(GbNumber.parse("0.12500000000000001"), "number|0.12500000000000001"),
        BINARY64(GbNumber.inexact(0.125), "number|0.125"),
        MONEY(Caller.usd("25.00"), "money|25.00");

        final Object value;
        final String rate;

        Amount(Object value, String rate) {
            this.value = value;
            this.rate = rate;
        }
    }

    static Stream<Arguments> matrix() {
        return Stream.concat(
                Stream.of("payment", "fee", "rate_change", "unrecognized").flatMap(kind ->
                        Stream.of(Amount.values()).map(amount -> Arguments.of("matrix", kind, amount))),
                Stream.of(Arguments.of("matrix_after_unknown_fee", "payment", Amount.MONEY),
                        Arguments.of("matrix_after_unknown_fee", "payment", Amount.STRING),
                        Arguments.of("matrix_after_unknown_fee", "fee", Amount.STRING),
                        Arguments.of("matrix_after_unknown_fee", "fee", Amount.NOTHING)));
    }

    @ParameterizedTest(name = "{0} {1} {2}")
    @MethodSource("matrix")
    void matchesNativeAmountMatrix(String mode, String kind, Amount amount) throws Exception {
        boolean afterUnknownFee = "matrix_after_unknown_fee".equals(mode);
        String[] args = {mode, kind, amount.name().toLowerCase(java.util.Locale.ROOT)};
        Diagnostic expected = matrixDiagnostic(kind, amount, afterUnknownFee);
        if (expected != null) {
            var error = assertThrows(GbRuntimeException.class, () -> Caller.runMatrix(args));
            assertEquals(expected.code(), error.code());
            assertEquals("stdlib/lending.bas", error.source());
            assertEquals(expected.line(), error.line());
            assertEquals(expected.column(), error.column());
            assertEquals(expected.message(), error.getMessage());
            assertCli(1, "", "runtime error at stdlib/lending.bas:" + expected.line()
                    + ":" + expected.column() + ": " + expected.message() + "\n", args);
        } else {
            if ("rate_change".equals(kind)) {
                Object expectedRate = amount == Amount.MISSING ? GbPrint.Missing.UNKNOWN : amount.value;
                assertEquals(expectedRate, Caller.matrixApply(args).get("rate"));
            }
            assertCli(0, matrixStdout(kind, amount, afterUnknownFee), "", args);
        }
    }

    private static Diagnostic matrixDiagnostic(String kind, Amount amount, boolean afterUnknownFee) {
        return switch (kind) {
            case "payment" -> {
                if (afterUnknownFee || amount == Amount.MISSING || amount == Amount.UNKNOWN) {
                    yield new Diagnostic(1003, 222, 9, "unknown cannot be used as a condition");
                }
                yield amount == Amount.MONEY ? null
                        : new Diagnostic(1003, 222, 14, "money comparison requires money values");
            }
            case "fee" -> switch (amount) {
                case NOTHING -> afterUnknownFee ? null
                        : new Diagnostic(1003, 258, 47, "cannot use '+' between money and nothing");
                case INTEGER, DECIMAL, BINARY64 -> new Diagnostic(1003, 258, 47,
                        "cannot use '+' between money and a plain number; money needs a currency -- write {USD}\"0.00\" rather than 0");
                default -> null;
            };
            case "rate_change" -> null;
            default -> new Diagnostic(2000, 270, 25,
                    "lending.apply: unknown event kind unrecognized -- use payment, fee or rate_change");
        };
    }

    private static String matrixStdout(String kind, Amount amount, boolean afterUnknownFee) {
        String accrued = "payment".equals(kind) ? "75.00" : "100.00";
        String paidInterest = "payment".equals(kind) ? "25.00" : "0.00";
        String interest = "payment".equals(kind) ? "175.00" : "200.00";
        String fees = "money|0.00";
        String total = "money|10" + interest;
        if ("fee".equals(kind)) {
            fees = switch (amount) {
                case MONEY -> "money|25.00";
                case STRING -> afterUnknownFee ? "string|unknown1" : "string|0.001";
                default -> "unknown|unknown";
            };
            total = switch (amount) {
                case MONEY -> "money|10225.00";
                case STRING -> "string|10200.00" + (afterUnknownFee ? "unknown1" : "0.001");
                default -> "unknown|unknown";
            };
        }
        return "10000.00|" + accrued + "|" + fees + "\n0.00|" + paidInterest + "|0.00\n"
                + "2026-02-01|" + ("rate_change".equals(kind) ? amount.rate : "number|0.12") + "\n"
                + (afterUnknownFee ? "2026-02-01|fee|10000.00|100.00|unknown|unknown\n" : "")
                + "2026-02-01|" + kind + "|10000.00|" + accrued + "|" + fees + "\n"
                + "10000.00|" + interest + "|" + fees + "\n" + total + "|0.00\n";
    }

    private void assertCli(String mode, int status, String stdout, String stderr) throws Exception {
        assertCli(status, stdout, stderr, mode);
    }

    private void assertCli(int status, String stdout, String stderr, String... args) throws Exception {
        Path out = cwd.resolve("stdout");
        Path err = cwd.resolve("stderr");
        String cp = Path.of(Lending.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                + File.pathSeparator + Path.of(Caller.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", cp, Caller.class.getName()));
        command.addAll(List.of(args));
        var builder = new ProcessBuilder(command)
                .directory(cwd.toFile()).redirectOutput(out.toFile()).redirectError(err.toFile());
        builder.environment().remove("JDK_JAVA_OPTIONS");
        Process process = builder.start();
        process.getOutputStream().close();
        boolean finished = process.waitFor(15, TimeUnit.SECONDS);
        if (!finished) process.destroyForcibly();
        assertTrue(finished, "Java caller did not exit: " + List.of(args));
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
                if (args.length == 3) runMatrix(args);
                else run(args[0]);
            } catch (GbRuntimeException error) {
                GbPrint.print(System.err, error.diagnostic());
                System.exit(1);
            }
        }

        static void run(String mode) {
            var loan = loan(mode);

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

        private static Map<String, Object> loan(String mode) {
            return Lending.loan(Map.of("principal", usd("10000.00"), "rate", GbNumber.parse("0.12"),
                    "term", GbNumber.integer(12), "opened", GbDateTime.parseCivil("2026-01-01"),
                    "basis", "amortized", "day_count", "actual/365",
                    "waterfall", "fee_after_principal".equals(mode)
                            ? "interest_principal_fees" : "fees_interest_principal"));
        }

        private static List<Map<String, Object>> matrixRows(String[] args) {
            String kind = args[1];
            Amount amount = Amount.valueOf(args[2].toUpperCase(java.util.Locale.ROOT));
            Map<String, Object> row = amount == Amount.MISSING
                    ? Map.of("on", FEB, "kind", kind) : event(FEB, kind, amount.value);
            return "matrix_after_unknown_fee".equals(args[0])
                    ? List.of(Map.of("on", FEB, "kind", "fee"), row) : List.of(row);
        }

        private static Map<String, Object> matrixApply(String[] args) {
            return Lending.apply(loan(args[0]), matrixRows(args), true);
        }

        private static void runMatrix(String[] args) {
            var state = matrixApply(args);
            Object feesDue = state.get("fees_due");
            Object rate = state.get("rate");
            line(state.get("balance"), state.get("accrued"), type(feesDue), feesDue);
            line(state.get("paid_principal"), state.get("paid_interest"), state.get("paid_fees"));
            line(state.get("last_accrued_to"), type(rate), rate);
            for (Object row : (List<?>) state.get("history")) {
                var h = (Map<?, ?>) row;
                Object fees = h.get("fees_due");
                line(h.get("on"), h.get("kind"), h.get("balance"), h.get("accrued"), type(fees), fees);
            }
            var quote = Lending.payoff(loan(args[0]), matrixRows(args), GbDateTime.parseCivil("2026-03-10"));
            line(quote.get("principal"), quote.get("interest"), type(quote.get("fees")), quote.get("fees"));
            line(type(quote.get("total")), quote.get("total"), quote.get("per_diem"));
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
            if (value instanceof GbNumber) return "number";
            if (value instanceof GbPrint.Missing missing) return missing.toString();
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
