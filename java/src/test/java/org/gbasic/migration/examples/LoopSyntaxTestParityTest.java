package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import org.gbasic.migration.examples.LoopSyntaxTest.Check;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LoopSyntaxTestParityTest {
    @Test
    void v01Golden() throws IOException {
        // examples/loop_syntax_test.bas:10–205
        GoldenTestSupport.assertStdout("examples/loop_syntax_test.bas", args -> LoopSyntaxTest.run(System.out, null));
    }

    @Test
    void v02PresentEnvironmentValueCausesOneMismatch() {
        // examples/loop_syntax_test.bas:12–19, 157–164, 196–205
        for (String present : List.of("", "provided")) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
                LoopSyntaxTest.run(out, present);
            }
            List<String> lines = bytes.toString(StandardCharsets.UTF_8).lines().toList();
            assertEquals(List.of("MISMATCH an unset variable falls back: expected 'fallback', got '" + present + "'"),
                    lines.stream().filter(line -> line.startsWith("MISMATCH")).toList());
            assertEquals(List.of("checks: 32", "mismatches: 1"), lines.subList(lines.size() - 2, lines.size()));
        }
    }

    @Test
    void v03IntermediateLoopAndAssignmentValues() {
        // examples/loop_syntax_test.bas:21–155, 178–194
        assertEquals(List.of("123", "123", "123", "abc", 42, "loop"), actuals(LoopSyntaxTest::terminators));
        assertEquals(List.of("14 13 12 24 23 34 ", "11 12 13 21 ", "11 21 ", "11 21 31 "),
                actuals(LoopSyntaxTest::countedLoopFlow));

        List<Object> values = actuals(LoopSyntaxTest::compoundAssignments);
        List<GbNumber> expected = List.of(GbNumber.integer(15), GbNumber.integer(12), GbNumber.integer(24),
                GbNumber.inexact(6.0));
        for (int i = 0; i < expected.size(); i++) {
            GbNumber actual = (GbNumber) values.get(i);
            assertEquals(expected.get(i).kind(), actual.kind());
            assertEquals(GbNumber.Order.EQUAL, expected.get(i).compare(actual));
        }
        assertEquals(List.of("abcd", "2026-08-28", "15.75", "6 days", 42, 25, "ABCD", 2),
                values.subList(4, values.size()));

        assertEquals(List.of("11 12 13 21 ", "11 21 31 "), actuals(LoopSyntaxTest::forEachFlow));
    }

    @Test
    void v04DefaultTestsPresenceNotTruthiness() {
        // examples/loop_syntax_test.bas:157–169
        assertEquals(List.of("fallback", "real", "gave", -1, 1, false, 0, ""),
                actuals(check -> LoopSyntaxTest.defaults(check, null)));
        assertEquals("fallback", LoopSyntaxTest.defaultValue(UNKNOWN, "fallback"));
        assertEquals("fallback", LoopSyntaxTest.defaultValue(NOTHING, "fallback"));
        assertEquals(0, LoopSyntaxTest.defaultValue(LoopSyntaxTest.find(List.of("a", "b"), "a"), -1));
    }

    private static List<Object> actuals(Consumer<Consumer<Check>> fixture) {
        List<Object> values = new ArrayList<>();
        fixture.accept(check -> values.add(check.actual()));
        return values;
    }
}
