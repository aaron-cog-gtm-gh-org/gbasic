package org.gbasic.migration.examples.credit_cookbook;

import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.date;
import static org.gbasic.migration.examples.credit_cookbook.Example01TheStatusTable.n;
import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbOps;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbWarnings;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.Money;
import org.gbasic.migration.stdlib.Credit;
import org.gbasic.migration.stdlib.Dates;
import org.gbasic.migration.stdlib.Finance;
import org.gbasic.migration.stdlib.Lending;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

class CreditCookbookMigrationTest {
    private static final String SOURCE = "examples/credit_cookbook/";
    private static final Example01TheStatusTable.Recipe UPSTREAM =
            new Example01TheStatusTable.Recipe("upstream_matrix");
    private static final int PROBE_RETURN_LINE = 20;

    @TempDir
    Path matrixWork;

    @Test
    void statusTable() throws IOException {
        golden("01_the_status_table", Example01TheStatusTable::main);
    }

    @Test
    void delinquency() throws IOException {
        golden("02_delinquency", Example02Delinquency::main);
        assertEquals(GbNumber.Kind.INTEGER,
                ((GbNumber) Example02Delinquency.dueBy(List.of(date("2026-02-01")), date("2026-02-01"))).kind());
    }

    @Test
    void migration() throws IOException {
        golden("03_migration", Example03Migration::main);
    }

    @Test
    void rollRates() throws IOException {
        golden("04_roll_rates", Example04RollRates::main);
    }

    @Test
    void vintage() throws IOException {
        golden("05_vintage", Example05Vintage::main);
    }

    @Test
    void losses() throws IOException {
        golden("06_losses", Example06Losses::main);
    }

    private static void golden(String name, Consumer<String[]> main) throws IOException {
        GoldenTestSupport.assertStdout(SOURCE + name + ".bas", main, "ignored");
    }

    @Test
    void delinquencyIsIndependentOfProcessTimeZone(@TempDir Path work) throws Exception {
        Path root = Path.of(System.getProperty("gbasic.repo.root")).toRealPath();
        byte[] expected = Files.readAllBytes(root.resolve(SOURCE + "02_delinquency.out"));
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        for (String zone : List.of("UTC", "America/New_York", "Asia/Kolkata")) {
            var child = new ProcessBuilder(java, "-cp", root.resolve("java/target/classes").toString(),
                    Example02Delinquency.class.getName());
            child.directory(work.toFile());
            child.environment().remove("JDK_JAVA_OPTIONS");
            child.environment().put("TZ", zone);
            child.redirectError(work.resolve("stderr").toFile());
            child.redirectOutput(work.resolve("stdout").toFile());
            Process process = child.start();
            try {
                assertTrue(process.waitFor(15, TimeUnit.SECONDS), zone);
                assertEquals(0, process.exitValue(), zone);
                assertArrayEquals(expected, Files.readAllBytes(work.resolve("stdout")), zone);
                assertArrayEquals(new byte[0], Files.readAllBytes(work.resolve("stderr")), zone);
            } finally {
                process.destroyForcibly();
            }
        }
    }

    @TestFactory
    Stream<DynamicTest> nativeValueMatrix() throws IOException {
        var source = getClass().getResourceAsStream("/wave-4-01-credit-native.tsv");
        assertNotNull(source);
        try (var in = new BufferedReader(new InputStreamReader(source, StandardCharsets.UTF_8))) {
            return in.lines().map(row -> row.split("\t", -1)).map(c -> DynamicTest.dynamicTest(
                    c[0] + " " + c[1] + " " + c[2], () -> {
                        if ("-1".equals(c[0])) compareUncaught(c);
                        else compare(c);
                    })).toList().stream();
        }
    }

    private void compareUncaught(String[] c) throws Exception {
        Path work = Files.createTempDirectory(matrixWork, "uncaught-");
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        var child = new ProcessBuilder(java, "-cp", System.getProperty("surefire.test.class.path"),
                UncaughtProgram.class.getName(), c[1], c[3]);
        child.directory(work.toFile());
        child.environment().remove("JDK_JAVA_OPTIONS");
        child.environment().put("TZ", "UTC");
        child.redirectError(work.resolve("stderr").toFile());
        child.redirectOutput(work.resolve("stdout").toFile());
        Process process = child.start();
        try {
            assertTrue(process.waitFor(15, TimeUnit.SECONDS), "Java subprocess timed out");
            assertEquals(Integer.parseInt(c[4]), process.exitValue(), "exit status");
            assertArrayEquals(capturedBytes(c[5]), Files.readAllBytes(work.resolve("stdout")), "stdout");
            byte[] stderr = Files.readAllBytes(work.resolve("stderr"));
            assertArrayEquals(capturedBytes(c[6]), stderr,
                    () -> "stderr and trace (actual:\n" + new String(stderr, StandardCharsets.UTF_8) + ")");
            String[] expected = new String(capturedBytes(c[7]), StandardCharsets.UTF_8).split("\n", 5);
            String[] actual = Files.readString(work.resolve("diagnostic")).split("\n", 5);
            assertEquals(expected[0], actual[0], "error code");
            assertEquals(expected[1], actual[1], "source");
            assertEquals(expected[2], actual[2], "line");
            assertEquals(expected[3], actual[3], "column");
            assertEquals(expected[4], actual[4], "message");
        } finally {
            process.destroyForcibly();
        }
    }

    public static final class UncaughtProgram {
        public static void main(String[] args) {
            UPSTREAM.run(() -> {
                GbPrint.print("before");
                try {
                    GbPrint.print(probe(args[0], (List<?>) read(List.of(args[1].split(" ")).iterator())));
                } catch (GbRuntimeException error) {
                    try {
                        Files.writeString(Path.of("diagnostic"), error.code() + "\n" + error.source() + "\n"
                                + error.line() + "\n" + error.column() + "\n" + error.getMessage());
                    } catch (IOException ioError) {
                        throw new java.io.UncheckedIOException(ioError);
                    }
                    throw error.addCallerFrame(new GbRuntimeException.Frame("main", null,
                            UPSTREAM.site(3, 3).source(), 3, 3));
                }
            });
        }

        private static Object probe(String operation, List<?> arguments) {
            try {
                return execute(0, operation, arguments);
            } catch (GbRuntimeException error) {
                throw error.addFrame(new GbRuntimeException.Frame("probe", null,
                        UPSTREAM.site(PROBE_RETURN_LINE, 3).source(), PROBE_RETURN_LINE, 3));
            }
        }
    }

    private static synchronized void compare(String[] c) {
        byte[] expectedOut = capturedBytes(c[5]);
        byte[] expectedErr = capturedBytes(c[6]);
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        PrintStream previous = System.err;
        int exit;
        try (var warningStream = new PrintStream(stderr, true, StandardCharsets.UTF_8);
                var out = new PrintStream(stdout, true, StandardCharsets.UTF_8)) {
            System.setErr(warningStream);
            GbWarnings.inNewRun(() -> {
                try {
                    int recipe = Integer.parseInt(c[0]);
                    List<?> args = (List<?>) read(List.of(c[3].split(" ")).iterator());
                    if ("pct_twice".equals(c[1])) {
                        GbPrint.print(out, execute(recipe, "pct", args));
                        GbPrint.print(out, execute(recipe, "pct", args));
                    } else {
                        GbPrint.print(out, project(c[1], execute(recipe, c[1], args)));
                    }
                } catch (GbRuntimeException error) {
                    String[] fields = new String(expectedOut, StandardCharsets.UTF_8).split("\n", 6);
                    assertEquals("ERROR", fields[0], error::diagnostic);
                    assertEquals(Integer.parseInt(fields[1]), error.code(), "error code");
                    assertEquals(fields[2], error.source(), "source");
                    assertEquals(Integer.parseInt(fields[3]), error.line(), "line");
                    assertEquals(Integer.parseInt(fields[4]), error.column(), "column");
                    assertEquals(fields[5], error.getMessage() + "\n", "message");
                    for (Object field : List.of("ERROR", error.code(), error.source(),
                            error.line(), error.column(), error.getMessage())) GbPrint.print(out, field);
                }
            });
            exit = 0;
        } finally {
            System.setErr(previous);
        }
        assertArrayEquals(expectedOut, stdout.toByteArray(), () -> "stdout (expected\n"
                + new String(expectedOut, StandardCharsets.UTF_8) + "actual\n" + stdout + ")");
        assertArrayEquals(expectedErr, stderr.toByteArray(), () -> "stderr (actual\n" + stderr + ")");
        assertEquals(Integer.parseInt(c[4]), exit);
    }

    private static byte[] capturedBytes(String payload) {
        return "-".equals(payload) ? new byte[0] : Base64.getDecoder().decode(payload);
    }

    private static Object project(String op, Object result) {
        var harness = new GbOps.Site("credit-matrix", 1, 1);
        return switch (op) {
            case "terms" -> List.of(GbOps.field(result, "opened", harness), GbOps.field(result, "principal", harness));
            case "entry", "plain", "payoff" -> List.of(GbOps.field(result, "id", harness),
                    GbOps.field(result, "events", harness));
            case "missing_balance", "early_recovery" -> GbOps.field(result, "count", harness);
            default -> result;
        };
    }

    private static Object execute(int recipe, String op, List<?> a) {
        Object x = a.get(0);
        Object y = a.size() > 1 ? a.get(1) : NOTHING;
        Object z = a.size() > 2 ? a.get(2) : NOTHING;
        Object w = a.size() > 3 ? a.get(3) : NOTHING;
        if (recipe == 0) {
            if (op.startsWith("finance.")) {
                return GbOps.libraryCall("finance", op.substring(8), UPSTREAM.site(PROBE_RETURN_LINE, 3),
                        () -> finance(op, a));
            }
            return switch (op) {
                case "credit.bucket" -> Credit.bucket(x, y, z);
                case "credit.check" -> Credit.check(x);
                case "credit.migration" -> Credit.migration(x, y, z);
                case "credit.roll_rates" -> Credit.rollRates(x, y, z);
                case "credit.vintage" -> Credit.vintage(x, y);
                case "credit.losses" -> Credit.losses(x, y);
                case "credit.observe" -> Credit.observe(x, y, z);
                case "lending.loan" -> Lending.loan(x);
                case "lending.payment" -> Lending.payment(x);
                case "lending.payoff" -> Lending.payoff(x, y, z);
                case "dates.between" -> Dates.between(x, y, z);
                case "dates.days_between" -> Dates.daysBetween(x, y);
                default -> throw new AssertionError(op);
            };
        }
        return switch (op) {
            case "terms" -> switch (recipe) {
                case 1 -> Example01TheStatusTable.terms(x, y);
                case 3 -> Example03Migration.terms(x, y);
                case 4 -> Example04RollRates.terms(x, y);
                case 5 -> Example05Vintage.terms(x, y);
                default -> throw new AssertionError(recipe);
            };
            case "plain" -> switch (recipe) {
                case 3 -> Example03Migration.plain(x, y, z, w);
                case 4 -> Example04RollRates.plain(x, y, z, w);
                case 5 -> Example05Vintage.plain(x, y, z, w);
                case 6 -> Example06Losses.plain(x, y, z, w);
                default -> throw new AssertionError(recipe);
            };
            case "entry" -> Example01TheStatusTable.entry(x, y, z);
            case "ymd" -> recipe == 1 ? Example01TheStatusTable.ymd(x) : Example02Delinquency.ymd(x);
            case "two" -> recipe == 1 ? Example01TheStatusTable.two(x) : Example02Delinquency.two(x);
            case "fill" -> switch (recipe) {
                case 1 -> Example01TheStatusTable.fill(x, y);
                case 2 -> Example02Delinquency.fill(x, y);
                case 3 -> Example03Migration.fill(x, y);
                case 5 -> Example05Vintage.pad(x, y);
                default -> throw new AssertionError(recipe);
            };
            case "due" -> Example02Delinquency.dueBy(x, y);
            case "method" -> Example02Delinquency.refuseMethod(x, y);
            case "stream" -> recipe == 3 ? Example03Migration.stream(x, y) : Example05Vintage.stream(x, y);
            case "payoff" -> recipe == 3 ? Example03Migration.paidOffAt(x, y, z, w) : Example05Vintage.prepaid(x, y, z, w);
            case "pct" -> recipe == 4 ? Example04RollRates.pct(x) : Example05Vintage.pct(x);
            case "at_age" -> Example05Vintage.atAge(x, y, z);
            case "at_risk" -> Example05Vintage.atRisk(x, y, z);
            case "empty_date" -> Example03Migration.refuseEmptyDate(x, y);
            case "missing_basis" -> Example05Vintage.refuseMissingBasis(x);
            case "loss_rows" -> Example06Losses.lossRows(x, y, z, w, a.get(4));
            case "missing_balance" -> Example06Losses.refuseMissingBalance(x, y);
            case "early_recovery" -> Example06Losses.refuseEarlyRecovery(x, y, z);
            default -> throw new AssertionError(op);
        };
    }

    private static Object finance(String op, List<?> args) {
        Object a = args.get(0);
        Object b = args.size() > 1 ? args.get(1) : NOTHING;
        Object c = args.size() > 2 ? args.get(2) : NOTHING;
        Object d = args.size() > 3 ? args.get(3) : NOTHING;
        Object e = args.size() > 4 ? args.get(4) : NOTHING;
        return switch (op) {
            case "finance.pmt" -> args.size() == 3 ? Finance.pmt(a, b, c) : Finance.pmt(a, b, c, d, e);
            case "finance.pv" -> Finance.pv(a, b, c, d, e);
            case "finance.fv" -> Finance.fv(a, b, c, d, e);
            case "finance.nper" -> Finance.nper(a, b, c, d, e);
            case "finance.rate" -> Finance.rate(a, b, c, d, e);
            case "finance.periodic" -> Finance.periodic(a, b);
            case "finance.effective" -> Finance.effective(a, b);
            case "finance.nominal" -> Finance.nominal(a, b);
            case "finance.continuous" -> Finance.continuous(a);
            case "finance.from_continuous" -> Finance.fromContinuous(a);
            case "finance.year_fraction" -> Finance.yearFraction(a, b, c);
            case "finance.accrue" -> Finance.accrue(a, b, c, d, e);
            case "finance.npv" -> Finance.npv(a, b);
            case "finance.irr" -> Finance.irr(a);
            case "finance.xnpv" -> Finance.xnpv(a, b, c);
            case "finance.xirr" -> Finance.xirr(a, b);
            case "finance.schedule" -> Finance.schedule(a, b, c).stream().map(row ->
                    record("period", row.period(), "payment", row.payment(),
                            "interest", row.interest(), "principal", row.principal(), "balance", row.balance())).toList();
            case "finance.sln" -> Finance.sln(a, b, c);
            case "finance.syd" -> Finance.syd(a, b, c, d);
            case "finance.ddb" -> Finance.ddb(a, b, c, d);
            default -> throw new AssertionError(op);
        };
    }

    private static Object read(Iterator<String> tokens) {
        String tag = tokens.next();
        return switch (tag) {
            case "R" -> {
                int size = Integer.parseInt(tokens.next());
                Map<String, Object> record = new LinkedHashMap<>();
                for (int i = 0; i < size; i++) record.put(tokens.next(), read(tokens));
                yield record;
            }
            case "A" -> {
                int size = Integer.parseInt(tokens.next());
                List<Object> array = new ArrayList<>();
                for (int i = 0; i < size; i++) array.add(read(tokens));
                yield array;
            }
            case "unknown" -> UNKNOWN;
            case "nothing" -> NOTHING;
            case "int" -> n(2);
            case "zero" -> n(0);
            case "one" -> n(1);
            case "decnum" -> GbNumber.parse("1.99999999999999999");
            case "binary64" -> GbNumber.parse("2e0");
            case "rate" -> GbNumber.parse("0.09");
            case "periods" -> n(12);
            case "term" -> n(24);
            case "low31" -> n(2147483647L);
            case "high31" -> n(2147483649L);
            case "billion" -> n(2500000000L);
            case "low53" -> n(9007199254740991L);
            case "at53" -> n(9007199254740992L);
            case "high53" -> n(9007199254740993L);
            case "low63" -> n(9223372036854775806L);
            case "high63" -> GbNumber.parse("9223372036854775809");
            case "big_usd" -> Money.of("USD", "2500000000.12");
            case "small_usd" -> Money.of("USD", "25.00");
            case "negative_usd" -> Money.of("USD", "-25.00");
            case "nan" -> GbNumber.inexact(Double.longBitsToDouble(0xfff8000000000000L));
            case "positive_inf" -> GbNumber.inexact(Double.POSITIVE_INFINITY);
            case "negative_inf" -> GbNumber.inexact(Double.NEGATIVE_INFINITY);
            case "negative_zero" -> GbNumber.inexact(-0.0);
            case "waterfall" -> "fees_interest_principal";
            case "day_count" -> "30/360";
            case "mba", "ots", "original", "outstanding", "quarter", "daily_simple",
                    "amortized", "payment", "fee", "rate_change", "days", "months", "month", "year", "end" -> tag;
            case "wide" -> n(2147483648L);
            case "wideNeg" -> n(-2147483648L);
            case "max" -> n(Long.MAX_VALUE);
            case "beyond" -> GbNumber.parse("9223372036854775808");
            case "true" -> true;
            case "string" -> "oops";
            case "array" -> List.of();
            case "record" -> Map.of();
            case "usd" -> Money.of("USD", "12000.00");
            case "eur" -> Money.of("EUR", "12000.00");
            case "jan" -> date("2026-01-01");
            case "feb" -> date("2026-02-01");
            case "mar" -> date("2026-03-01");
            case "oct" -> date("2026-10-01");
            case "nov" -> date("2026-11-01");
            case "dec" -> date("2026-12-01");
            case "x1" -> "X1";
            case "x2" -> "X2";
            case "other" -> "Y";
            case "q" -> "Q";
            case "current" -> "current";
            case "charged" -> "charged_off";
            case "loan" -> Example01TheStatusTable.terms(date("2026-01-01"), Money.of("USD", "12000.00"));
            default -> throw new AssertionError(tag);
        };
    }
}
