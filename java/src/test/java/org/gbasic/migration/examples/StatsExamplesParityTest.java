package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.stdlib.Stats;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.parallel.ResourceLock;

import static org.gbasic.migration.runtime.GbNumber.Kind.DECIMAL;
import static org.gbasic.migration.runtime.GbNumber.Kind.INEXACT;
import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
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
        assertEquals("8.493793", GbPrint.format(tail.round(6)));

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
}
