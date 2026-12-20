package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.stdlib.Stats;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;

import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.gbasic.migration.runtime.GbValues.num;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ResourceLock("java.lang.System.out")
@ResourceLock("java.lang.System.err")
class Wave2StatsExamplesTest {
    @Test
    void econRecipes() throws Exception {
        GoldenTestSupport.assertStdout("examples/cookbook_econ_test.bas", CookbookEconTest::main, "unused");
    }

    @Test
    void socialRecipesAndSeededSideEffect() throws Exception {
        Stats.seedRandom(num(11));
        GoldenTestSupport.assertStdout("examples/cookbook_social_test.bas", CookbookSocialTest::main);
        // Native result from appending the matching sample call after line 156.
        assertEquals("[4,0,2,3]", format(nextSample()));
    }

    @Test
    void exactArmaAndArimaWithShortSeriesRefusal() throws Exception {
        GoldenTestSupport.assertStdout("examples/stats_arima_mle_test.bas", StatsArimaMleTest::main);
    }

    @Test
    void autoregressionDifferencingCssAndFitRefusals() throws Exception {
        GoldenTestSupport.assertStdout("examples/stats_arima_test.bas", StatsArimaTest::main);
    }

    @Test
    void clusteringLinkagesPcaRefusalsAndSeededSideEffect() throws Exception {
        Stats.seedRandom(num(11));
        GoldenTestSupport.assertStdout("examples/stats_cluster_test.bas", StatsClusterTest::main);
        // Native result from appending the matching sample call after line 70.
        assertEquals("[5,4,3,2]", format(nextSample()));
    }

    @Test
    void correlationEffectSizesAndDomainRefusals() throws Exception {
        GoldenTestSupport.assertStdout("examples/stats_correlation_test.bas", StatsCorrelationTest::main);
    }

    @Test
    void classicalDistributionsAndParameterGuards() throws Exception {
        GoldenTestSupport.assertStdout("examples/stats_dist_test.bas", StatsDistTest::main);
    }

    @Test
    void expandedDistributionsAndParameterGuards() throws Exception {
        GoldenTestSupport.assertStdout("examples/stats_distribution_test.bas", StatsDistributionTest::main);
    }

    @Test
    void socialFactorLeadComparisonUsesAbsoluteValuesAndTiesGoToFirst() {
        // examples/cookbook_social_test.bas:148–156: cluster IDs are relative; ties pick 0.
        var first = List.of(num(-2), num(1));
        var second = List.of(num(1), num(-2));
        var tie = List.of(num(-1), num(1));
        assertTrue(CookbookSocialTest.hasTwoCleanBlocks(List.of(tie, first, first, second, second, second)));
        assertTrue(CookbookSocialTest.hasTwoCleanBlocks(List.of(second, second, second, tie, first, first)));
        assertFalse(CookbookSocialTest.hasTwoCleanBlocks(List.of(first, first, first, second, second, tie)));
        assertFalse(CookbookSocialTest.hasTwoCleanBlocks(List.of(first, first, first, first, first, first)));
    }

    @Test
    void classicalDiscreteBoundariesPreserveWideCountsAndExactFloors() {
        // examples/stats_dist_test.bas:42,50–51 extend to a 2^31 count and a sub-unit floor.
        assertNumber("1", GbNumber.Kind.INTEGER, Stats.binomPmf(num(2147483648L), num(2147483648L), num(1)));
        assertNumber("1", GbNumber.Kind.INTEGER, Stats.poisPmf(parse("0.999999999999999999"), num(0)));
        assertNumber("0", GbNumber.Kind.INTEGER, Stats.poisPmf(parse("0.999999999999999999e0"), num(0)));
    }

    @Test
    void uniformQuantileKeepsExactComparisonAndWarnsOnlyAfterGuards() {
        // examples/stats_distribution_test.bas:9,24; stdlib/stats.bas:4143–4153.
        var stderr = new ByteArrayOutputStream();
        var previous = System.err;
        try (var capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            assertSame(UNKNOWN, Stats.uniformQuantile(parse("1.00000000000000001"), num(2), num(8)));
            assertNumber("8", GbNumber.Kind.INEXACT,
                    Stats.uniformQuantile(parse("1.00000000000000001e0"), num(2), num(8)));
            assertNumber("0.100000000000000002", GbNumber.Kind.DECIMAL,
                    Stats.uniformQuantile(parse("0.5"), parse("0.100000000000000001"), parse("0.100000000000000003")));
            assertSame(UNKNOWN, Stats.uniformQuantile(parse("1.5"), num(Long.MAX_VALUE), num(-1)));
            assertEquals("", stderr.toString(StandardCharsets.UTF_8));
            assertNumber("4.611686018427388e+18", GbNumber.Kind.INEXACT,
                    Stats.uniformQuantile(parse("0.5"), num(-1), num(Long.MAX_VALUE)));
        } finally {
            System.setErr(previous);
        }
        assertEquals("warning: this difference of two exact integers does not fit a whole number the runtime can hold,"
                + " so the answer is approximate from here on at stdlib/stats.bas:4153:27 [2112]\n",
                stderr.toString(StandardCharsets.UTF_8));
    }

    @Test
    void negativeBinomialRejectsInvalidSizeBeforeEvaluatingLog() {
        // examples/stats_distribution_test.bas:21,26; stdlib/stats.bas:4443–4457.
        assertSame(UNKNOWN, Stats.negbinomPmf(num(0), num(0), num(1)));
        var error = assertThrows(GbError.class, () -> Stats.negbinomPmf(num(0), num(3), num(1)));
        assertEquals("log of a non-positive number", error.getMessage());
        assertEquals(1003, error.code());
        assertEquals("stdlib/stats.bas", error.source());
        assertEquals(4457, error.line());
        assertEquals(82, error.column());
    }

    private static Object nextSample() {
        return Stats.sample(List.of(num(0), num(1), num(2), num(3), num(4), num(5)), num(4));
    }

    private static void assertNumber(String display, GbNumber.Kind kind, Object value) {
        assertEquals(kind, assertInstanceOf(GbNumber.class, value).kind());
        assertEquals(display, format(value));
    }
}
