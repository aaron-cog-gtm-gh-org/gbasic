package org.gbasic.migration.stdlib;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbValues;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.*;

class LendingApplyMatrixTest {
    private static final GbDateTime OPENED = GbDateTime.parseCivil("2026-01-01");
    private static final GbDateTime EVENT_ON = GbDateTime.parseCivil("2026-02-01");
    private static final GbDateTime QUOTE_ON = GbDateTime.parseCivil("2026-03-10");
    private static final Money USD = Money.of("USD", "25");

    private record Result(int status, GbRuntimeException error, byte[] stdout, byte[] stderr) {}

    static Stream<Arguments> cases() throws Exception {
        try (var reader = new BufferedReader(new InputStreamReader(LendingApplyMatrixTest.class
                .getResourceAsStream("/lending-cookbook/apply_matrix.tsv"), StandardCharsets.UTF_8))) {
            return reader.lines().map(line -> line.split("\t", -1))
                    .map(fields -> Arguments.of(fields[0] + "/" + fields[1] + "/" + fields[2], fields)).toList().stream();
        }
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("cases")
    void matchesGeneratedNativeCase(String label, String[] expected) {
        Result actual = exercise(expected[0], expected[1], expected[2]);
        assertEquals(Integer.parseInt(expected[3]), actual.status(), () -> new String(actual.stderr(), StandardCharsets.UTF_8));
        if (actual.status() == 1) {
            var error = actual.error();
            assertEquals(Integer.parseInt(expected[4]), error.code());
            assertEquals(expected[5], error.source());
            assertEquals(Integer.parseInt(expected[6]), error.line());
            assertEquals(Integer.parseInt(expected[7]), error.column());
            assertEquals(expected[8], error.getMessage());
        }
        assertArrayEquals(decodeStream(expected[9]), actual.stdout(), "stdout");
        assertArrayEquals(decodeStream(expected[10]), actual.stderr(), "stderr");
    }

    private static byte[] decodeStream(String value) {
        return "-".equals(value) ? new byte[0] : Base64.getDecoder().decode(value);
    }

    private static Result exercise(String mode, String field, String type) {
        Object value = switch (type) {
            case "missing", "unknown" -> UNKNOWN;
            case "nothing" -> NOTHING;
            case "string" -> "invalid";
            case "integer" -> GbNumber.integer(100);
            case "decimal" -> GbNumber.parse("0.12500000000000001");
            case "binary64" -> GbNumber.inexact(0.125);
            case "usd" -> USD;
            case "eur" -> Money.of("EUR", "25");
            case "array" -> List.of(GbNumber.integer(1), GbNumber.integer(2));
            case "record" -> Map.of("sample", GbNumber.integer(1));
            case "date" -> OPENED;
            case "boolean" -> true;
            case "duration" -> new GbDuration(0, 0, 0, 1, 0, 0, 0);
            case "wide53" -> GbNumber.parse("9007199254740993");
            case "wide63" -> GbNumber.parse("9223372036854775808");
            case "wide64" -> GbNumber.parse("18446744073709551616");
            default -> throw new AssertionError(type);
        };
        var loan = GbValues.record(
                "principal", Money.of("USD", "10000"), "rate", GbNumber.parse("0.12"),
                "term", GbNumber.integer(12), "opened", OPENED, "basis", "amortized",
                "waterfall", "fees_interest_principal", "day_count", "actual/365",
                "periods_per_year", GbNumber.integer(12));
        String kind = mode.startsWith("event-") ? mode.substring(6).replace("-next", "")
                : "loan-payment".equals(mode) ? "payment" : "fee";
        var row = GbValues.record("on", EVENT_ON, "kind", kind, "amount", USD);
        if ("loan-daily".equals(mode)) {
            loan.put("basis", "daily_simple");
            row.put("kind", "rate_change");
            row.put("amount", GbNumber.parse("0.10"));
        }
        if ("row-opened-nothing".equals(mode)) loan.put("opened", NOTHING);
        if (mode.startsWith("loan-")) set(loan, field, type, value);
        if (mode.startsWith("event-")) set(row, field, type, value);
        List<?> events = switch (mode) {
            case "loan-empty" -> List.of();
            case "row", "row-opened-nothing" -> List.of(value);
            case "event-rate_change-next" -> List.of(row, Map.of("on", QUOTE_ON, "kind", "fee", "amount", USD));
            default -> List.of(row);
        };
        Object asOf = "as_of".equals(mode) ? value : QUOTE_ON;
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        var out = new PrintStream(stdout, false, StandardCharsets.UTF_8);
        var err = new PrintStream(stderr, false, StandardCharsets.UTF_8);
        boolean applying = true;
        try {
            if (mode.startsWith("public-")) {
                GbPrint.print(out, invoke(mode.substring(7), field, type, value, loan));
                return new Result(0, null, stdout.toByteArray(), stderr.toByteArray());
            }
            GbPrint.print(out, Lending.apply(loan, events, true));
            applying = false;
            GbPrint.print(out, Lending.payoff(loan, events, asOf));
            return new Result(0, null, stdout.toByteArray(), stderr.toByteArray());
        } catch (GbRuntimeException error) {
            GbPrint.print(err, error.diagnostic());
            if (!"stdlib/lending.bas".equals(error.source())) {
                if (mode.startsWith("public-") && !error.diagnostic().contains("in library lending")) {
                    GbPrint.print(err, "  in library lending");
                }
                GbPrint.print(err, "  in main  <matrix caller>:" + (mode.startsWith("public-") ? 8 : applying ? 10 : 12) + ":3");
            }
            return new Result(1, error, stdout.toByteArray(), stderr.toByteArray());
        } catch (GbError error) {
            var runtime = new GbRuntimeException((int) error.code(), error.getMessage(), error.source(),
                    (int) error.line(), (int) error.column());
            GbPrint.print(err, runtime.diagnostic() + "\n  in library lending\n  in main  <matrix caller>:8:3");
            return new Result(1, runtime, stdout.toByteArray(), stderr.toByteArray());
        }
    }

    private static Object invoke(String function, String field, String type, Object value, Map<String, Object> loan) {
        var row = GbValues.record("on", EVENT_ON, "kind", "payment", "amount", USD);
        var accounts = GbValues.record("receivable", "AR", "cash", "CASH", "interest_income", "INT", "fee_income", "FEE");
        var ar = GbValues.record("code", "AR", "name", "AR", "kind", "asset", "side", "debit");
        var chart = GbValues.record("AR", ar, "CASH", true, "INT", true, "FEE", true);
        if (field.startsWith("loan.")) set(loan, field.substring(5), type, value);
        if (function.equals("schedule") && field.equals("loan.term") && type.startsWith("wide")) {
            loan.put("principal", NOTHING);
        }
        if (field.startsWith("row.")) set(row, field.substring(4), type, value);
        if (field.startsWith("accounts.")) set(accounts, field.substring(9), type, value);
        if (field.startsWith("chart.AR.")) set(ar, field.substring(9), type, value);
        else if (field.startsWith("chart.")) set(chart, field.substring(6), type, value);
        Object l = field.equals("loan") ? value : loan;
        Object events = field.equals("events") ? value : List.of(field.equals("row") ? value : row);
        Object first = field.equals("first") ? value : Money.of("USD", "10000");
        Object second = field.equals("second") ? value : USD;
        return switch (function) {
            case "loan" -> Lending.loan(l);
            case "period_rate" -> Lending.periodRate(l);
            case "payment" -> Lending.payment(l);
            case "schedule" -> Lending.schedule(l).stream().map(item -> GbValues.record(
                    "period", item.period(), "payment", item.payment(), "interest", item.interest(),
                    "principal", item.principal(), "balance", item.balance())).toList();
            case "apply" -> Lending.apply(l, events, field.equals("history") ? value : true);
            case "payoff" -> Lending.payoff(l, events, field.equals("as_of") ? value : QUOTE_ON);
            case "entries" -> Lending.entries(field.equals("chart") ? value : chart, l, events,
                    field.equals("accounts") ? value : accounts).stream().map(entry -> GbValues.record(
                            "date", entry.date(), "memo", entry.memo(), "lines", entry.lines().stream()
                                    .map(line -> GbValues.record("account", line.account(), "amount", line.amount(),
                                            "currency", line.currency(), "side", line.side())).toList())).toList();
            case "ltv" -> Lending.ltv(first, second);
            case "dti" -> Lending.dti(first, second);
            case "payment_to_income" -> Lending.paymentToIncome(first, second);
            case "dscr" -> Lending.dscr(first, second);
            default -> throw new AssertionError(function);
        };
    }

    private static void set(Map<String, Object> record, String field, String type, Object value) {
        if ("missing".equals(type)) record.remove(field);
        else record.put(field, value);
    }
}
