package org.gbasic.migration.stdlib;

import static org.gbasic.migration.runtime.GbOps.Comparison.EQ;
import static org.gbasic.migration.runtime.GbOps.Comparison.NE;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.LocalTime;
import java.util.Base64;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;
import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.Money;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

class Wave3AuditMatrixTest {
    private static final GbDateTime DATE = GbDateTime.parseCivil("2024-02-29");
    private static final GbDateTime NEXT = GbDateTime.parseCivil("2024-03-01");
    private static final Map<String, Object> CAL = Dates.calendar(
            Map.of("hours", Map.of("open", "09:00", "close", "17:00")));
    private static final GbDuration HOUR = GbDuration.exactSeconds(3600);

    @TestFactory
    Stream<DynamicTest> nativeCases() throws Exception {
        try (var reader = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/wave-3-audit-native.tsv"), StandardCharsets.UTF_8))) {
            return reader.lines().skip(1).map(line -> line.split("\t", -1))
                    .map(row -> DynamicTest.dynamicTest(row[0], () -> compare(row))).toList().stream();
        }
    }

    private static void compare(String[] expected) throws Exception {
        String args = new String(decode(expected[10]), StandardCharsets.UTF_8);
        String stdout = "";
        String stderr = "";
        int exit = 0;
        long code = 0;
        String source = "";
        long line = 0;
        long column = 0;
        String message = "";
        try {
            stdout = GbPrint.format(invoke(expected[1], args)) + "\n";
        } catch (GbRuntimeException error) {
            exit = 1;
            code = error.code();
            source = error.source();
            line = error.line();
            column = error.column();
            message = error.getMessage();
            int callerLine = expected[0].startsWith("callback.") ? 16 : 12;
            stderr = error.addCallerFrame(new GbRuntimeException.Frame("main", null, "<matrix caller>", callerLine, 1))
                    .diagnostic() + "\n";
        } catch (GbError error) {
            exit = 1;
            code = error.code();
            source = error.source();
            line = error.line();
            column = error.column();
            message = error.getMessage();
            stderr = new GbRuntimeException((int) code, message, source, (int) line, (int) column).diagnostic() + "\n";
        } catch (Finio.FileException error) {
            exit = 1;
            code = error.code();
            source = error.source();
            line = error.line();
            column = error.column();
            message = normalizeFileError(error.getMessage());
            stderr = normalizeFileError(error.diagnostic()) + "\n";
        }
        assertEquals(expected[2], String.valueOf(exit), stdout + stderr);
        assertEquals(expected[3], String.valueOf(code), "code");
        assertEquals(expected[4], source, "source");
        assertEquals(expected[5], String.valueOf(line), message);
        assertEquals(expected[6], String.valueOf(column), message);
        assertEquals(expected[7], message, "message");
        assertArrayEquals(decode(expected[8]), stdout.getBytes(StandardCharsets.UTF_8), "stdout: " + stdout);
        assertArrayEquals(decode(expected[9]), stderr.getBytes(StandardCharsets.UTF_8), "stderr: " + stderr);
    }

    private static byte[] decode(String text) {
        return Base64.getDecoder().decode(text);
    }

    private static String normalizeFileError(String text) {
        return text.replace("file: ../java", "file: java")
                .replaceFirst(" (?=/)[^\\s]*/wave3-finio-[^/\\s]*/fixture(?:/child)? ", " <fixture> ");
    }

    private static Money usd(String amount) {
        return Money.of("USD", amount);
    }

    private static Object value(String token) {
        return switch (token) {
            case "unknown" -> UNKNOWN;
            case "nothing" -> NOTHING;
            case "array" -> List.of();
            case "record" -> Map.of();
            case "string" -> "bad";
            case "integer" -> GbNumber.integer(1);
            case "decimal" -> GbNumber.parse("1.5");
            case "inexact" -> GbNumber.parse("1.5e0");
            case "wide" -> GbNumber.parse("9007199254740993");
            case "money" -> usd("5");
            case "eur" -> Money.of("EUR", "5");
            case "date" -> DATE;
            case "next_day" -> NEXT;
            case "civil" -> "2024-02-29";
            case "time" -> GbDateTime.time(LocalTime.NOON, GbDateTime.Precision.MINUTE);
            case "time_stamp" -> GbDateTime.parseCivil("2024-02-29 12:00:00");
            case "closed" -> Dates.calendar(Map.of("weekend", List.of("thursday")));
            case "cal" -> CAL;
            case "cal_list" -> List.of(CAL);
            case "hour" -> HOUR;
            case "clock" -> "09:00";
            case "days" -> "days";
            case "bounds" -> Map.of("from", DATE, "count", 1);
            case "series" -> Map.of("every", GbDuration.exactSeconds(86400));
            case "tiny" -> usd("0.000001");
            case "neg_tiny" -> usd("-0.000001");
            case "zero" -> usd("0");
            case "small" -> usd("0.005001");
            default -> GbCodec.decode(token);
        };
    }

    private static Object nestedValue(Object token) {
        if (token instanceof List<?> list) return list.stream().map(Wave3AuditMatrixTest::nestedValue).toList();
        if (token instanceof Map<?, ?> map) {
            var values = new LinkedHashMap<>();
            map.forEach((key, item) -> values.put(key, nestedValue(item)));
            return values;
        }
        return value((String) token);
    }

    private static Object invoke(String method, String operands) throws Exception {
        if (method.startsWith("callback_")) return callback(method.substring("callback_".length()));
        if (method.startsWith("trace_")) return trace(method.substring("trace_".length()));
        if ("eq".equals(method)) {
            String[] terms = operands.split("\t");
            Object lhs = GbCodec.decode(terms[0]);
            Object rhs = GbCodec.decode(terms[1]);
            var site = new GbOps.Site("probe.bas", 12, 1);
            return List.of(GbOps.compare(EQ, lhs, rhs, site), GbOps.compare(NE, lhs, rhs, site));
        }
        if (method.startsWith("file_")) {
            if (method.startsWith("file_write_") || method.startsWith("file_scan_")) return fileOperation(method);
            if (method.equals("file_permission") || method.equals("file_symlink_loop")) {
                Path dir = Files.createTempDirectory("wave3-finio-");
                Path fixture = dir.resolve("fixture");
                try {
                    if (method.equals("file_permission")) {
                        Files.createFile(fixture, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("---------")));
                        org.junit.jupiter.api.Assumptions.assumeFalse(Files.isReadable(fixture),
                                "permission refusal requires an unprivileged user");
                    } else {
                        Files.createSymbolicLink(fixture, fixture.getFileName());
                    }
                    return Finio.readFile(FinioAll.registry(), fixture, Map.of());
                } finally {
                    Files.deleteIfExists(fixture);
                    Files.delete(dir);
                }
            }
            String path = switch (method) {
                case "file_missing" -> "java/no-wave3-audit-file.xml";
                case "file_directory" -> "java";
                case "file_not_directory" -> "java/pom.xml/child";
                default -> throw new IllegalArgumentException(method);
            };
            return Finio.readFile(FinioAll.registry(), Path.of("..", path), Map.of());
        }
        if ("-".equals(operands)) return witness(method);
        List<?> values;
        if (method.startsWith("nested_")) {
            values = (List<?>) nestedValue(GbCodec.decode(operands));
            method = method.substring("nested_".length());
        } else {
            values = Stream.of(operands.split(",")).map(Wave3AuditMatrixTest::value).toList();
        }
        Object a = values.get(0);
        Object b = values.size() > 1 ? values.get(1) : null;
        Object c = values.size() > 2 ? values.get(2) : null;
        return switch (method) {
            case "dayname" -> Dates.dayname(a);
            case "days_between" -> Dates.daysBetween(a, b);
            case "end_of_month" -> Dates.endOfMonth(a);
            case "start_of_month" -> Dates.startOfMonth(a);
            case "next_monday" -> Dates.nextMonday(a);
            case "next_tuesday" -> Dates.nextTuesday(a);
            case "next_wednesday" -> Dates.nextWednesday(a);
            case "next_thursday" -> Dates.nextThursday(a);
            case "next_friday" -> Dates.nextFriday(a);
            case "next_saturday" -> Dates.nextSaturday(a);
            case "next_sunday" -> Dates.nextSunday(a);
            case "previous_monday" -> Dates.previousMonday(a);
            case "previous_tuesday" -> Dates.previousTuesday(a);
            case "previous_wednesday" -> Dates.previousWednesday(a);
            case "previous_thursday" -> Dates.previousThursday(a);
            case "previous_friday" -> Dates.previousFriday(a);
            case "previous_saturday" -> Dates.previousSaturday(a);
            case "previous_sunday" -> Dates.previousSunday(a);
            case "calendar" -> Dates.calendar(a);
            case "is_business_day" -> Dates.isBusinessDay(a, b);
            case "next_business_day" -> Dates.nextBusinessDay(a, b);
            case "previous_business_day" -> Dates.previousBusinessDay(a, b);
            case "add_business_days" -> Dates.addBusinessDays(a, b, c);
            case "business_days_between" -> Dates.businessDaysBetween(a, b, c);
            case "merge" -> Dates.merge(a);
            case "between" -> Dates.between(a, b, c);
            case "at" -> Dates.at(a, b);
            case "matches" -> Dates.matches(a, b, c);
            case "select" -> Dates.select(a, b, c);
            case "series" -> Dates.series(a, b, c);
            case "is_business_time" -> Dates.isBusinessTime(a, b);
            case "add_business_hours" -> Dates.addBusinessHours(a, b, c);
            case "business_hours_between" -> Dates.businessHoursBetween(a, b, c);
            case "ltv" -> Lending.ltv(a, b);
            case "dti" -> Lending.dti(a, b);
            case "payment_to_income" -> Lending.paymentToIncome(a, b);
            case "dscr" -> Lending.dscr(a, b);
            default -> throw new IllegalArgumentException(method);
        };
    }

    private static Object trace(String method) throws Exception {
        var loan = Map.of("principal", usd("120.004999"), "rate", GbNumber.parse("0.125"), "term", 3,
                "opened", DATE, "basis", "daily_simple", "waterfall", "interest_principal_fees",
                "day_count", usd("1"), "periods_per_year", 12);
        var deposit = Map.of("opened", DATE, "balance", usd("5"), "rate", GbNumber.parse("0.125"),
                "day_count", usd("1"), "balance_method", "daily", "crediting", 7);
        var periods = Map.of("rate", GbNumber.parse("0.125"), "periods_per_year", 0);
        var empty = Finio.registry(List.of());
        var raw = new Finio.Raw("x");
        var layout = List.of(new Finio.Field("x", 0, 1));
        var source = Finio.openText(raw, Map.of("format", "test", "revision", "1"));
        var doc = new Finio.Document("bad", "1", "exact", List.of(), source,
                List.of(), Map.of(), List.of(), false);
        return switch (method) {
            case "loan" -> Lending.loan(loan);
            case "loan_local" -> Lending.loan(Map.of());
            case "payment" -> Lending.payment(periods);
            case "schedule" -> Lending.schedule(periods);
            case "service" -> Lending.apply(loan, List.of(Map.of("on", NEXT, "kind", "fee", "amount", usd("1"))), false);
            case "entries" -> Lending.entries(Map.of(), Map.of("opened", NOTHING, "principal", usd("5")), List.of(),
                    Map.of("receivable", "recv", "cash", "cash", "interest_income", "interest", "fee_income", "fee"));
            case "account" -> Deposits.account(Map.of());
            case "deposit_apply" -> Deposits.apply(deposit, List.of(), NEXT);
            case "tiered_rate" -> Deposits.tieredRate(List.of(), usd("5"), "whole");
            case "certificate" -> Deposits.certificate(deposit);
            case "matures" -> Deposits.matures(Map.of("opened", DATE, "term_days", "bad"));
            case "redeem" -> Deposits.redeem(deposit, NEXT);
            case "credit_bucket" -> Credit.bucket(List.of(1), 2, "ots");
            case "credit_check" -> Credit.check(Map.of());
            case "credit_migration" -> Credit.migration(List.of(), NEXT, DATE);
            case "credit_roll_rates" -> Credit.rollRates(List.of(), NEXT, DATE);
            case "credit_losses" -> Credit.losses(Map.of(), Map.of());
            case "finio_open_text" -> Finio.openText(raw, Map.of("framing", "fixed"));
            case "finio_source_text" -> Finio.sourceText(Map.of());
            case "finio_layout" -> Finio.layout(List.of());
            case "finio_render" -> Finio.render(layout, Map.of());
            case "finio_concepts" -> Finio.concepts(List.of(Map.of()));
            case "finio_location" -> Finio.location("bad", Map.of());
            case "finio_describe_location" -> Finio.describeLocation(Map.of("kind", "bad"));
            case "finio_source_value" -> Finio.sourceValue(source, layout, 1, "x");
            case "finio_semantic_value" -> Finio.semanticValue("x", "x", List.of(), List.of());
            case "finio_read_field" -> Finio.readField(source, layout, 0, "x", "bad");
            case "finio_check_specification_source" -> Finio.checkSpecificationSource(Map.of("source_type", "bad"), "source");
            case "finio_check_test_vector" -> Finio.checkTestVector(Map.of(), "vector");
            case "finio_check_registry_entry" -> Finio.checkRegistryEntry(Map.of());
            case "finio_adapter_rule" -> Finio.adapterRule(Map.of());
            case "finio_adapter" -> Finio.adapter(new Finio.Adapter("dummy", List.of(),
                    null, null, null, null, null, Map.of(), false));
            case "finio_registry" -> Finio.registry(List.of(FinioPain001.adapter(), FinioPain001.adapter()));
            case "finio_find_adapter" -> Finio.findAdapter(FinioAll.registry(), "bad");
            case "finio_read_text" -> Finio.readText(empty, raw, Map.of());
            case "finio_validate" -> Finio.validate(empty, doc);
            case "finio_classify_write" -> Finio.classifyWrite(empty, doc);
            case "finio_write_text" -> Finio.writeText(empty, doc);
            case "finio_write_file_local" -> Finio.writeFile(empty, doc, Path.of("unused"));
            case "finio_loss_note" -> Finio.lossNote("bad", Map.of());
            case "finio_coverage" -> Finio.coverage(List.of(new Finio.Field("x", -1, 1)), 1);
            default -> throw new IllegalArgumentException(method);
        };
    }

    private static Object callback(String method) throws Exception {
        var raw = new Finio.Raw("x");
        var source = Finio.openText(raw, Map.of("format", "audit", "revision", "1"));
        var doc = new Finio.Document("audit", "1", "exact", List.of(), source,
                List.of(), Map.of(), List.of(), false);
        var adapter = new Finio.Adapter("audit", List.of("1"),
                text -> { throw callbackError(3); }, (src, revision) -> { throw callbackError(6); },
                input -> { throw callbackError(3); }, input -> { throw callbackError(3); },
                input -> {
                    if (method.contains("classify")) throw callbackError(3);
                    return Map.of("classification", "representable");
                }, Map.of(), false);
        var registry = Finio.registry(List.of(adapter));
        var options = Map.<String, Object>of("adapter", "audit", "framing", "lines");
        return switch (method) {
            case "identify" -> Finio.identify(registry, raw);
            case "read_text_recognise" -> Finio.readText(registry, raw, Map.of("adapter", "audit"));
            case "read_text" -> Finio.readText(registry, raw, options);
            case "read_file" -> Finio.readFile(registry, Path.of("pom.xml"), options);
            case "validate" -> Finio.validate(registry, doc);
            case "classify_write" -> Finio.classifyWrite(registry, doc);
            case "write_text", "write_text_classify" -> Finio.writeText(registry, doc);
            case "write_file" -> Finio.writeFile(registry, doc, Path.of("unused"));
            case "scan" -> Finio.scan(registry, Path.of("../tests/finio/pain"));
            default -> throw new IllegalArgumentException(method);
        };
    }

    private static GbRuntimeException callbackError(int line) {
        return new GbRuntimeException(2000, "callback refused", "<audit callback>", line, 5);
    }

    private static Object fileOperation(String method) throws Exception {
        boolean write = method.startsWith("file_write_");
        String failure = method.substring(method.indexOf('_', 5) + 1);
        Path dir = Files.createTempDirectory("wave3-finio-");
        Path fixture = dir.resolve("fixture");
        Path path = fixture;
        var denied = PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("---------"));
        try {
            switch (failure) {
                case "directory" -> Files.createDirectory(fixture);
                case "permission" -> {
                    Files.createDirectory(fixture, denied);
                    org.junit.jupiter.api.Assumptions.assumeFalse(Files.isReadable(fixture));
                    if (write) path = fixture.resolve("child");
                }
                case "not_directory" -> {
                    Files.createFile(fixture);
                    path = fixture.resolve("child");
                }
                case "missing" -> {
                    if (write) path = fixture.resolve("child");
                }
                case "symlink_loop" -> Files.createSymbolicLink(fixture, fixture.getFileName());
                case "unreadable" -> {
                    Files.createDirectory(fixture);
                    Files.createDirectory(fixture.resolve("nested"));
                    Files.createSymbolicLink(fixture.resolve("dangling"), Path.of("missing"));
                    Files.createFile(fixture.resolve("denied"), denied);
                    org.junit.jupiter.api.Assumptions.assumeFalse(Files.isReadable(fixture.resolve("denied")));
                }
                default -> throw new AssertionError(method);
            }
            var registry = FinioAll.registry();
            if (write) {
                var doc = Finio.readFile(registry, Path.of("../tests/finio/pain/payments.xml"), Map.of());
                return Finio.writeFile(registry, doc, path, true);
            }
            var scan = Finio.scan(registry, path);
            String original = path.toString();
            return org.gbasic.migration.runtime.GbValues.record(
                    "examined", scan.examined(), "files", scan.files().stream().map(p -> p.toString().replace(original, "<fixture>")).toList(),
                    "counts", scan.counts(), "unknown", scan.unknown(), "ambiguous", scan.ambiguous(),
                    "unreadable", scan.unreadable().stream().map(e -> org.gbasic.migration.runtime.GbValues.record(
                            "file", e.file().toString().replace(original, "<fixture>"),
                            "why", e.why().replace(original, "<fixture>"))).toList());
        } finally {
            if ("permission".equals(failure)) Files.setPosixFilePermissions(fixture, PosixFilePermissions.fromString("rwx------"));
            try (var paths = Files.walk(dir)) {
                for (Path child : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(child);
            }
        }
    }

    private static Object witness(String method) {
        return switch (method) {
            case "deposit_tier" -> Deposits.tieredRate(
                    List.of(Map.of("from", usd("0"), "rate", GbNumber.parse("0.1")),
                            Map.of("from", usd("2"), "rate", "high")), usd("5"), "whole");
            case "deposit_trace" -> Deposits.tieredInterest(
                    List.of(Map.of("from", usd("0"), "rate", UNKNOWN)), usd("5"), DATE, NEXT, "actual/365");
            case "lending_trace" -> Lending.periodRate(Map.of("rate", GbNumber.parse("0.125"), "periods_per_year", 0));
            case "credit_trace" -> Credit.vintage(
                    List.of(Map.of("id", "r", "opened", NOTHING, "as_of", DATE, "status", "current", "balance", usd("67"))),
                    Map.of("basis", "original", "bad", List.of("charged_off"), "cohort_by", "quarter"));
            case "credit_stacked_trace" -> Credit.observe(List.of(Map.of("id", "r", "loan",
                    Map.of("rate", "bad", "periods_per_year", 12, "term", 2, "principal", usd("5")),
                    "events", List.of())), List.of(), "mba");
            case "lending_period_zero" -> Lending.payoff(Map.of("opened", DATE, "principal", usd("67"),
                    "rate", GbNumber.parse("0.1"), "basis", "amortized", "periods_per_year", 0), List.of(), NEXT);
            case "credit_observe_zero" -> Credit.observe(List.of(Map.of("id", "r", "loan",
                    Map.of("periods_per_year", 0), "events", List.of())), List.of(NEXT), "mba");
            case "finance_nper_zero" -> Finance.nper(0, usd("0"), usd("5"), 0, "end");
            case "finance_periodic_zero" -> Finance.periodic(GbNumber.parse("0.12"), 0);
            case "finance_pmt_zero" -> Finance.pmt(GbNumber.parse("1e-20"), 1, usd("5"));
            case "finance_pv_zero" -> Finance.pv(GbNumber.parse("-0.9999999999999999"), 50, usd("5"));
            case "finance_date_trace" -> Finance.yearFraction(value("time"), DATE, "actual/365");
            case "dates_fractional_hours" -> Dates.addBusinessHours(DATE,
                    Map.of("years", 0, "months", 0, "total_seconds", GbNumber.parse("0.5")), CAL);
            case "dates_nested_merge" -> Dates.merge(List.of(UNKNOWN));
            case "dates_nested_calendar" -> Dates.calendar(Map.of("weekend", UNKNOWN));
            case "dates_nested_series" -> Dates.series(value("series"), Map.of("from", DATE, "count", UNKNOWN), CAL);
            default -> throw new IllegalArgumentException(method);
        };
    }
}
