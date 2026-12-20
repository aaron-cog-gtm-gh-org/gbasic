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
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.stdlib.Stats;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.gbasic.migration.runtime.GbNumber.Kind.DECIMAL;
import static org.gbasic.migration.runtime.GbNumber.Kind.INEXACT;
import static org.gbasic.migration.runtime.GbNumber.parse;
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
class StatsExamplesParityTest {
    @TestFactory
    Stream<DynamicTest> fixedPrograms() {
        return Stream.of(
                new Example("econ", StatsEconTest::main),
                new Example("expdesign", StatsExpdesignTest::main),
                new Example("garch", StatsGarchTest::main),
                new Example("glm_factors", StatsGlmFactorsTest::main),
                new Example("glm", StatsGlmTest::main),
                new Example("inference", StatsInferenceTest::main),
                new Example("mediation", StatsMediationTest::main),
                new Example("normal", StatsNormalTest::main))
                .map(example -> dynamicTest(example.name(), () -> {
                    String source = "examples/stats_" + example.name() + "_test.bas";
                    var stderr = new ByteArrayOutputStream();
                    PrintStream previous = System.err;
                    try (var capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
                        System.setErr(capture);
                        GoldenTestSupport.assertStdout(source, example.main());
                        GoldenTestSupport.assertStdout(source, example.main(), "ignored");
                    } finally {
                        System.setErr(previous);
                    }
                    assertEquals(0, stderr.size(), stderr::toString);
                }));
    }

    @Test
    void designAndGarchDomainRefusals() {
        // examples/stats_expdesign_test.bas:35-38, examples/stats_garch_test.bas:18-19
        var oneGroup = List.of(ints(1, 2, 3));
        assertSame(UNKNOWN, Stats.anovaTwoway(List.of(List.of(ints(1, 2), ints(3, 4)))));
        assertSame(UNKNOWN, Stats.anovaRepeated(oneGroup));
        assertSame(UNKNOWN, Stats.tukeyHsd(oneGroup));
        assertSame(UNKNOWN, Stats.garchFit(ints(1, 2, 3)));
    }

    @Test
    void regressionAndInferenceDomainRefusals() {
        // examples/stats_glm_factors_test.bas:32-34, stats_glm_test.bas:67-69,
        // examples/stats_inference_test.bas:79-81
        assertSame(UNKNOWN, Stats.dummyCode(List.of("A", "A")));
        assertSame(UNKNOWN, Stats.interaction(ints(1, 2), ints(1)));
        assertSame(UNKNOWN, Stats.ordinalRegression(ints(0, 1), List.of()));
        assertSame(UNKNOWN, Stats.multinomialRegression(ints(0, 1), List.of(ints(1, 2))));
        assertSame(UNKNOWN, Stats.anovaOneway(List.of(ints(1, 2, 3))));
        assertSame(UNKNOWN, Stats.tTest1sample(ints(5), num(0)));
    }

    @Test
    void econAndNormalDomainRefusals() {
        // stdlib/stats.bas:6823-6833,6970-6985; examples/stats_normal_test.bas:23-25
        assertSame(UNKNOWN, Stats.adfTest(ints(1, 2, 3, 4, 5), num(-1), "c"));
        assertSame(UNKNOWN, Stats.simpleReturns(ints(0, 1)));
        assertSame(UNKNOWN, Stats.normalPdf(num(0), num(0), num(0)));
        assertSame(UNKNOWN, Stats.normalQuantile(parse("1.5"), num(0), num(1)));
    }

    @Test
    void exactNumbersSurviveAdjacentBoundaries() {
        // Native observations: java/src/test/resources/stats_native_exact_boundaries.{bas,stdout}.
        var below = parse("0.99999999999999999");
        var above = parse("1.00000000000000001");
        assertSame(UNKNOWN, Stats.normalQuantile(above, num(0), num(1)));
        assertSame(UNKNOWN, Stats.normalQuantile(parse("0.99999999999999999e0"), num(0), num(1)));
        var tail = (GbNumber) Stats.normalQuantile(below, num(0), num(1));
        assertEquals(INEXACT, tail.kind());
        assertEquals("8.49379321937904", GbPrint.format(tail));

        var interaction = (List<?>) Stats.interaction(List.of(above, below), ints(1, 1));
        assertEquals("[1.00000000000000001,0.99999999999999999]", GbPrint.format(interaction));
        assertEquals(List.of(DECIMAL, DECIMAL), interaction.stream().map(GbNumber.class::cast)
                .map(GbNumber::kind).toList());
    }

    @Test
    void mediationReseedsAndAdvancesTheSharedStream() throws Exception {
        // examples/stats_mediation_test.bas:17-22,35; native next draw after the whole example.
        Stats.seedRandom(num(123));
        GoldenTestSupport.assertStdout("examples/stats_mediation_test.bas", StatsMediationTest::main);
        assertEquals("[20,20,10,10,20]", GbPrint.format(Stats.resample(ints(10, 20, 30, 40, 50), num(5))));
    }

    @Test
    void shortMediationRefusesWithoutDrawing() {
        // stdlib/stats.bas:2146-2150 exits before the resampling loop.
        Stats.seedRandom(num(42));
        var before = GbPrint.format(Stats.resample(ints(10, 20, 30, 40, 50), num(5)));
        Stats.seedRandom(num(42));
        assertSame(UNKNOWN, Stats.mediation(ints(1, 2), ints(1, 2), ints(1, 2), num(10)));
        assertEquals(before, GbPrint.format(Stats.resample(ints(10, 20, 30, 40, 50), num(5))));
    }

    private static List<GbNumber> ints(long... values) {
        return java.util.Arrays.stream(values).mapToObj(GbNumber::integer).toList();
    }

    private record Example(String name, Consumer<String[]> main) {}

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

    @ParameterizedTest
    @CsvSource({
            "0, 13835058055282163712, 2.0069714688349962e+18",
            "0, 17293822569102704640, 1.584202952411716e+19",
            "-6917529027641081856, 6917529027641081856, -4.910557558806086e+18",
            "-13835058055282163712, -2305843009213693952, -9.522243577233474e+18",
            "0, 9223372036854774784, 6.618657487262385e+18",
            "0, 9223372036854775807, 6.618657487262384e+18",
            "0, 9223372036854775808, 6.618657487262384e+18",
            "9223372036854775808, 10376293541461622784, 1.0077422001082925e+19",
            "0, 2147483648, 713858202",
            "0, 18446744073709551616, 0",
            "0, 36893488147419103232, 0"
    })
    void randomIntUsesTheNativeUnsignedSpan(String lower, String upper, String expected) {
        Stats.seedRandom(num(42));
        GbNumber draw = Stats.randomInt(parse(lower), parse(upper), "wide.gbas", 2, 1);
        assertEquals(INEXACT, draw.kind());
        assertEquals(expected, format(draw));
        assertEquals("0.2524601084204602", format(Stats.random()));
    }

    @Test
    void randomIntRejectsDrawsBelowTheUnsignedThreshold() {
        Stats.seedRandom(num(42));
        GbNumber upper = parse("11529215046068469760");
        assertEquals("4.31281447804869e+18", format(Stats.randomInt(num(0), upper, "wide.gbas", 2, 1)));
        assertEquals("6.905326781841503e+18", format(Stats.randomInt(num(0), upper, "wide.gbas", 3, 1)));
        assertEquals("0.3400066410786572", format(Stats.random()));
    }

    @ParameterizedTest
    @CsvSource({
            "-1.5, 9223372036854775808, random_int bounds must be whole numbers",
            "9223372036854775808, 0, random_int upper bound is below the lower bound"
    })
    void randomIntPreservesLocatedWideBoundRefusals(String lower, String upper, String message) {
        var error = assertThrows(GbError.class,
                () -> Stats.randomInt(parse(lower), parse(upper), "wide.gbas", 2, 1));
        assertEquals(1003, error.code());
        assertEquals("wide.gbas", error.source());
        assertEquals(2, error.line());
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
