package org.gbasic.migration.examples.automation_lab;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GbWarnings;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;

import static org.gbasic.migration.examples.automation_lab.Example02ExplainChange.*;
import static org.gbasic.migration.runtime.GbNumber.integer;
import static org.gbasic.migration.runtime.GbNumber.parse;
import static org.gbasic.migration.runtime.GbPrint.format;
import static org.junit.jupiter.api.Assertions.*;

class Wave302AutomationLabTest {
    private static final String LAB = "examples/automation_lab/";
    private static final String WEIGH_WARNING = "warning: local function 'weigh' shadows 'weigh' from library 'insight' "
            + "(stdlib/insight.bas:560); unqualified calls use the local, and 'insight.weigh' reaches the library one at "
            + LAB + "03_what_to_do.bas:92:1 [2102]\n";
    private static final String COMPARE_NOTE = "note: local function 'compare' has the same name as a built-in; "
            + "unqualified calls in this file use this function at " + LAB + "10_two_causes_at_once.bas:141:1 [2102]\n";
    private static final String TRIM_REFUSAL = "insight.explain_change: max_causes above 1 needs "
            + "null: \"siblings_permuted\" -- trimming the reference changes the statistic, and the t threshold is a formula "
            + "for the untrimmed one. The permuted null takes its threshold from the statistic actually used, so it "
            + "follows the trim; the t formula does not and would report causes that are not there";

    @TempDir Path scratch;

    private record Program(String name, Class<?> target, String diagnostic) {}

    @TestFactory Stream<DynamicTest> nativeTrackedGoldensAndDiagnostics() {
        return Stream.of(new Program("02_explain_change", Example02ExplainChange.class, ""),
                new Program("03_what_to_do", Example03WhatToDo.class, WEIGH_WARNING),
                new Program("06_why_might_it_be", Example06WhyMightItBe.class, ""),
                new Program("09_a_seasonal_measure", Example09ASeasonalMeasure.class, ""),
                new Program("10_two_causes_at_once", Example10TwoCausesAtOnce.class, COMPARE_NOTE),
                new Program("11_a_high_cardinality_dimension", Example11AHighCardinalityDimension.class, ""))
                .map(p -> DynamicTest.dynamicTest(p.name(), () -> compareCli(p)));
    }

    private void compareCli(Program program) throws Exception {
        Path root = Path.of(System.getProperty("gbasic.repo.root"));
        Path sandbox = Files.createDirectory(scratch.resolve(program.name()));
        Path stdout = scratch.resolve(program.name() + ".stdout"), stderr = scratch.resolve(program.name() + ".stderr");
        Path classpath = Path.of(program.target().getProtectionDomain().getCodeSource().getLocation().toURI());
        var arguments = new ArrayList<String>();
        arguments.add(Path.of(System.getProperty("java.home"), "bin", "java").toString());
        ManagementFactory.getRuntimeMXBean().getInputArguments().stream()
                .filter(arg -> arg.startsWith("-javaagent:") && arg.contains("org.jacoco.agent"))
                .forEach(arguments::add);
        arguments.addAll(List.of("-cp", classpath.toString(), program.target().getName(), "ignored"));
        var command = new ProcessBuilder(arguments)
                .directory(sandbox.toFile()).redirectOutput(stdout.toFile()).redirectError(stderr.toFile());
        command.environment().remove("JDK_JAVA_OPTIONS");
        Process process = command.start();
        try {
            assertTrue(process.waitFor(90, TimeUnit.SECONDS), "example did not exit");
            assertEquals(0, process.exitValue());
            assertArrayEquals(Files.readAllBytes(root.resolve(LAB + program.name() + ".out")), Files.readAllBytes(stdout));
            assertArrayEquals(program.diagnostic().getBytes(StandardCharsets.UTF_8), Files.readAllBytes(stderr));
            try (var files = Files.list(sandbox)) {
                assertEquals(0, files.count(), "examples only report, never perform the proposed action");
            }
        } finally {
            process.destroyForcibly();
        }
    }

    @Test void recipe02V2_preservesSeededIndexAndPlantScope() {
        var planted = Example02ExplainChange.build(4242, true).toRows();
        var quiet = Example02ExplainChange.build(4242, false).toRows();
        assertEquals(3600, planted.size());
        assertEquals(List.of("769.3389817404772", "967.3251707110842", "1112.2566792279936"),
                Stream.of(0, 1, 301).map(i -> format(planted.get(i).get("revenue"))).toList());
        assertEquals(GbNumber.Kind.INEXACT, ((GbNumber) planted.get(301).get("revenue")).kind());
        assertEquals(30, changedOnly(planted, quiet, Map.of("store", "Northeast-2", "category", "Outdoor", "period", integer(1))));
        var a = look(4242, true);
        var b = look(77, false);
        assertTrue(clears(section(a, "strength")));
        assertFalse(clears(section(b, "strength")));
        assertEquals(false, a.get("shares_reportable"));
        assertEquals(false, b.get("shares_reportable"));
    }

    @Test void recipe03V2_zeroIsNotAnActionAndAmountsStayExact() {
        var streams = capture(() -> {
            Example03WhatToDo.weigh("break even", integer(-25000), integer(15000), parse("0.6"));
            Example03WhatToDo.weigh("above zero", integer(-25001), integer(15000), parse("0.6"));
        });
        assertEquals("""
                  break even:
                    loss taken as    -25000
                    expected benefit 15000
                    cost             -15000
                    expected value   0
                    -> DO NOT ACT
                  above zero:
                    loss taken as    -25001
                    expected benefit 15001
                    cost             -15000
                    expected value   1
                    -> ACT
                """, streams.out());
        assertEquals("", streams.err());
    }

    @Test void recipe03_exactnessWarningIsLocatedAndOncePerSite() {
        var streams = capture(() -> GbWarnings.inNewRun(() -> {
            for (int i = 0; i < 2; i++) Example03WhatToDo.weigh("overflow", integer(Long.MAX_VALUE), integer(15000), integer(2));
        }));
        assertEquals("""
                  overflow:
                    loss taken as    9223372036854775807
                    expected benefit -9.223372036854776e+18
                    cost             -15000
                    expected value   -9.223372036854776e+18
                    -> DO NOT ACT
                """.repeat(2), streams.out());
        assertEquals("warning: this product of two exact integers does not fit a whole number the runtime can hold, "
                + "so the answer is approximate from here on at " + LAB + "03_what_to_do.bas:93:22 [2112]\n", streams.err());
    }

    @Test void recipe03_overflowedDisplayDoesNotChangeDecision() {
        var streams = capture(() -> GbWarnings.inNewRun(() -> {
            Example03WhatToDo.weigh("overflow", integer(Long.MIN_VALUE), integer(Long.MIN_VALUE), integer(1));
            Example03WhatToDo.weigh("overflow", integer(-Long.MAX_VALUE), integer(-2), integer(1));
        }));
        assertEquals("""
                  overflow:
                    loss taken as    -9223372036854775808
                    expected benefit -9.223372036854776e+18
                    cost             -9.223372036854776e+18
                    expected value   -9.223372036854776e+18
                    -> ACT
                  overflow:
                    loss taken as    -9223372036854775807
                    expected benefit 9223372036854775807
                    cost             2
                    expected value   -9.223372036854776e+18
                    -> ACT
                """, streams.out());
        String warning = "warning: this difference of two exact integers does not fit a whole number the runtime can hold, "
                + "so the answer is approximate from here on at " + LAB + "03_what_to_do.bas:";
        assertEquals(warning + "93:15 [2112]\n" + warning + "98:41 [2112]\n" + warning + "94:16 [2112]\n", streams.err());
    }

    @Test void recipe06V2_tiesAndNoPatternRefusal() {
        var weighed = Example06WhyMightItBe.weigh(Example06WhyMightItBe.investigate());
        var scores = records(weighed, "hypotheses");
        assertEquals(List.of("1", "1", "5", "12", "15"), scores.stream().map(h -> format(h.get("predicted"))).toList());
        assertEquals(List.of("0", "0", "4", "11", "14"), scores.stream().map(h -> format(h.get("over_predicted"))).toList());
        assertTrue(scores.stream().allMatch(h -> Boolean.FALSE.equals(h.get("explains"))));
        assertEquals(1, records(weighed, "indistinguishable").size());
        assertEquals(false, weighed.get("leader_is_separable"));
        assertRefusal(575, 13, "insight.weigh: this finding has no cell that cleared its threshold, so there is no pattern "
                + "to explain -- weighing hypotheses against nothing would rank stories by how little they claim",
                () -> Example06WhyMightItBe.weigh(look(77, false)));
    }

    @Test void recipe09V2_seasonalFactorsAndPlantAreIndependentOfTheComparison() {
        var categories = List.of("Toys", "Electronics", "Apparel", "Grocery", "Home", "Outdoor");
        var expected = List.of(List.of("3", "0.5"), List.of("2", "0.7"), List.of("1.4", "0.9"),
                List.of("1.15", "1"), List.of("1.1", "1"), List.of("0.6", "0.5"));
        for (int i = 0; i < categories.size(); i++) {
            String category = categories.get(i);
            var december = Example09ASeasonalMeasure.seasonalIndex(category, "prior_dec");
            var january = Example09ASeasonalMeasure.seasonalIndex(category, "jan");
            var pair = expected.get(i);
            assertEquals(pair, List.of(format(december), format(january)));
            assertEquals(parse(pair.get(0)).kind(), december.kind());
            assertEquals(parse(pair.get(1)).kind(), january.kind());
            assertTrue(sameValue(december, Example09ASeasonalMeasure.seasonalIndex(category, "dec")));
            assertTrue(sameValue(january, Example09ASeasonalMeasure.seasonalIndex(category, "prior_jan")));
        }
        assertEquals(20, changedOnly(Example09ASeasonalMeasure.build(true).toRows(),
                Example09ASeasonalMeasure.build(false).toRows(), Map.of("region", "West", "category", "Grocery", "period", "jan")));
    }

    @Test void recipe10V2_refusalsKeepNativeLocationAndPrecedence() {
        assertRefusal(250, 13, TRIM_REFUSAL, () -> Example10TwoCausesAtOnce.look(2, 3, "siblings", 200));
        assertRefusal(235, 13, "insight.explain_change: max_causes 2147483648 would leave -2147483624 cells to define "
                + "ordinary out of 24 -- allowing for that many simultaneous causes in a search this narrow means there "
                + "is no population left to judge them against", () -> Example10TwoCausesAtOnce.look(2, 2147483648L, "siblings_permuted", 199));
        assertRefusal(278, 17, "insight.explain_change: a permuted threshold at alpha 0.05 over 1 run(s) needs at least 200 "
                + "draws and has 199 -- with fewer, the threshold is just the largest draw and its coverage is not the alpha "
                + "you asked for. Raise `draws`, or use null: \"siblings\" and accept its tail-weight assumption instead",
                () -> Example10TwoCausesAtOnce.look(2, 3, "siblings_permuted", 199));
    }

    @Test void recipe11V2_eachCutHasFixedSupportAndChangesOnlyTheWatchedSku() {
        for (int cells : List.of(24, 240, 1200)) {
            GbNumber perCell = integer(12000).divide(integer(cells));
            assertEquals(GbNumber.Kind.INEXACT, perCell.kind());
            var quiet = Example11AHighCardinalityDimension.build(cells, perCell, -1, integer(1)).toRows();
            var planted = Example11AHighCardinalityDimension.build(cells, perCell, 0, parse("0.25")).toRows();
            assertEquals(24000, quiet.size());
            assertEquals(12000, quiet.stream().filter(row -> sameValue(integer(1), row.get("period"))).count());
            assertEquals(12000 / cells, changedOnly(planted, quiet, Map.of("sku", "S0", "period", integer(1))));
        }
    }

    private static int changedOnly(List<Map<String, Object>> planted, List<Map<String, Object>> quiet, Map<String, Object> cell) {
        assertEquals(quiet.size(), planted.size());
        int changed = 0;
        for (int i = 0; i < planted.size(); i++) {
            Map<String, Object> a = planted.get(i), b = quiet.get(i);
            assertEquals(a.keySet(), b.keySet());
            assertTrue(a.keySet().stream().filter(key -> !key.equals("revenue")).allMatch(key -> sameValue(a.get(key), b.get(key))));
            if (sameValue(a.get("revenue"), b.get("revenue"))) continue;
            assertTrue(cell.entrySet().stream().allMatch(e -> sameValue(a.get(e.getKey()), e.getValue())));
            changed++;
        }
        return changed;
    }

    private static boolean sameValue(Object a, Object b) {
        return a instanceof GbNumber x && b instanceof GbNumber y
                ? x.kind() == y.kind() && x.compare(y) == GbNumber.Order.EQUAL : Objects.equals(a, b);
    }

    private static void assertRefusal(int line, int column, String message, Runnable step) {
        var error = assertThrows(GbRuntimeException.class, step::run);
        assertEquals(2000, error.code());
        assertEquals("stdlib/insight.bas", error.source());
        assertEquals(line, error.line());
        assertEquals(column, error.column());
        assertEquals(message, error.getMessage());
    }

    private record Streams(String out, String err) {}

    private static Streams capture(Runnable action) {
        var stdout = new ByteArrayOutputStream();
        var stderr = new ByteArrayOutputStream();
        PrintStream previousOut = System.out, previousErr = System.err;
        try (var out = new PrintStream(stdout, true, StandardCharsets.UTF_8);
             var err = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setOut(out);
            System.setErr(err);
            action.run();
        } finally {
            System.setOut(previousOut);
            System.setErr(previousErr);
        }
        return new Streams(stdout.toString(StandardCharsets.UTF_8), stderr.toString(StandardCharsets.UTF_8));
    }
}
