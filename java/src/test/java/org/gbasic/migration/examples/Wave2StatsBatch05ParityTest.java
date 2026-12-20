package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.stdlib.Stats;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.parallel.ResourceLock;

import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.gbasic.migration.runtime.GbValues.number;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

@ResourceLock("java.lang.System.out")
@ResourceLock("java.lang.System.err")
class Wave2StatsBatch05ParityTest {
    @TestFactory
    Stream<DynamicTest> v01AndV02GoldensAndRefusals() {
        return Stream.of(
                golden("ols", StatsOlsTest::main),
                golden("optimize", StatsOptimizeTest::main),
                golden("power", StatsPowerTest::main),
                golden("proportions", StatsProportionsTest::main),
                golden("reliability", StatsReliabilityTest::main),
                golden("resample", StatsResampleTest::main),
                golden("robust_se", StatsRobustSeTest::main),
                golden("timeseries", StatsTimeseriesTest::main));
    }

    private static DynamicTest golden(String name, Consumer<String[]> main) {
        String source = "examples/stats_" + name + "_test.bas";
        return dynamicTest(source, () -> {
            String stderr = captureStderr(() -> GoldenTestSupport.assertStdout(source, main));
            assertEquals("", stderr);
        });
    }

    @Test
    void resampleV03KeepsTheNativeStreamPositionAfterBootstrap() throws Exception {
        GoldenTestSupport.assertStdout("examples/stats_resample_test.bas", StatsResampleTest::main);
        GbNumber next = Stats.random();
        assertEquals(GbNumber.Kind.INEXACT, next.kind());
        assertEquals("0.6932162392976512", format(next));
    }

    @Test
    void resampleR01BoundsRefusalsCarryTheNativeCallSite() {
        assertRandomIntRefusal(number("1.5"), num(6), "rng-fractional.gbas",
                "random_int bounds must be whole numbers");
        assertRandomIntRefusal(num(6), num(1), "rng-reversed.gbas",
                "random_int upper bound is below the lower bound");
    }

    private static void assertRandomIntRefusal(GbNumber lower, GbNumber upper, String file, String message) {
        var error = assertThrows(GbError.class, () -> Stats.randomInt(lower, upper, file, 1, 1));
        assertEquals(1003, error.code());
        assertEquals(file, error.source());
        assertEquals(1, error.line());
        assertEquals(1, error.column());
        assertEquals(message, error.getMessage());
    }

    @Test
    void olsR01CrossProductOverflowWarnsAndKeepsExactCount() throws Exception {
        // Native fixture: java/src/test/resources/stats_native_warning.bas:4.
        String warning = captureStderr(() -> {
            var fit = (Map<?, ?>) Stats.ols(List.of(num(1), num(3), num(5), num(7)),
                    List.of(num(0), num(1), num(2), num(4000000000L)));
            var count = (GbNumber) fit.get("n");
            assertEquals(GbNumber.Kind.INTEGER, count.kind());
            assertEquals("4", format(count));
        });
        assertEquals("warning: this product of two exact integers does not fit a whole number the runtime "
                + "can hold, so the answer is approximate from here on at stdlib/matrix.bas:65:37 [2112]\n", warning);
    }

    @Test
    void timeseriesR03AndPowerR03RespectExactDecimalBoundaries() {
        // stats_native_exact_boundaries.bas:46–48 and stats_native_branches.bas:16.
        var difference = ((List<?>) Stats.diff(List.of(number("0.100000000000000001"),
                number("0.100000000000000003")), num(1))).get(0);
        assertEquals(GbNumber.Kind.DECIMAL, ((GbNumber) difference).kind());
        assertEquals("0.000000000000000002", format(difference));
        var series = List.of(num(1), num(3), num(7));
        assertEquals("[2]", format(Stats.diff(series, number("1.00000000000000001"))));
        assertSame(UNKNOWN, Stats.ewma(series, number("1.00000000000000001")));
        assertSame(UNKNOWN, Stats.powerTtest(number("0.5"), number("1.99999999999999999"), number("0.05"), num(2)));
    }

    private static String captureStderr(CheckedRunnable run) throws Exception {
        var bytes = new ByteArrayOutputStream();
        PrintStream previous = System.err;
        try (var capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            run.run();
        } finally {
            System.setErr(previous);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    @FunctionalInterface
    private interface CheckedRunnable {
        void run() throws Exception;
    }
}
