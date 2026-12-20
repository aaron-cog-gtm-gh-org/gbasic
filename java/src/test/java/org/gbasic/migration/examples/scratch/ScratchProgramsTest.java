package org.gbasic.migration.examples.scratch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.LocalDate;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.StdoutCapture;
import org.junit.jupiter.api.Test;

/**
 * Scratch ports. No tracked golden exists; each baseline under
 * src/test/resources/baselines/scratch was captured from ./gbasic running the
 * unchanged source (docs/specs/<Program>.md, section 7).
 */
class ScratchProgramsTest {
    private static Path baseline(String name) {
        return Path.of("src/test/resources/baselines/scratch", name);
    }

    // ---- exploratory_parser_condition_disambiguation.bas
    @Test
    void parserConditionBaseline() throws Exception {
        GoldenTestSupport.assertStdoutAgainst(baseline("exploratory_parser_condition_disambiguation.out"),
                ExploratoryParserConditionDisambiguation::main);
    }

    @Test
    void epcdR04LoweredModifierComparesLowerCase() {
        // :16-22
        assertTrue(ExploratoryParserConditionDisambiguation.LOWERED.compare("BOB", "=", "bob"));
        assertFalse(ExploratoryParserConditionDisambiguation.LOWERED.compare("Bob", "!=", "BOB"));
        assertFalse(ExploratoryParserConditionDisambiguation.OVERLAP.compare("Bob", "=", "bob"));
        assertEquals("Bob", ExploratoryParserConditionDisambiguation.overlap("Bob"));
        assertTrue(ExploratoryParserConditionDisambiguation.lower(GbNumber.integer(1)) instanceof GbNumber);
    }

    @Test
    void epcdR03CompareOperators() {
        var p = new Object() {
            boolean c(Object a, String op, Object b) {
                return ExploratoryParserConditionDisambiguation.compare(a, op, b);
            }
        };
        GbNumber n17 = GbNumber.integer(17);
        GbNumber n18 = GbNumber.integer(18);
        assertFalse(p.c(n17, ">=", n18));
        assertTrue(p.c(n18, ">=", n18));
        assertTrue(p.c(n17, "<", n18));
        assertTrue(p.c(n17, "<=", n18));
        assertTrue(p.c(n18, ">", n17));
        assertTrue(p.c(n17, "!=", n18));
        GbNumber nan = GbNumber.inexact(Double.NaN);
        assertFalse(p.c(nan, "=", nan));
        assertTrue(p.c(nan, "!=", nan));
        assertTrue(p.c("Bob", "<", "bob"));
        assertTrue(p.c("ab", "<", "abc"));
        assertTrue(p.c("\uD83D\uDE00", ">", "\uFFFF"));
        assertTrue(p.c(true, "=", true));
        assertTrue(p.c(true, "!=", false));
        assertThrows(GbError.class, () -> p.c(true, "<", false));
        assertThrows(GbError.class, () -> p.c("a", "<>", "b"));
    }

    // ---- exploratory_precision_equality.bas
    @Test
    void precisionEqualityBaseline() throws Exception {
        GoldenTestSupport.assertStdoutAgainst(baseline("exploratory_precision_equality.out"),
                ExploratoryPrecisionEquality::main);
    }

    @Test
    void epeR01DifferentPrecisionIsNeverEqual() {
        // observed: {date}"2026" = {date}"2026-01-01" is false, != is true
        GbDateTime year = ExploratoryPrecisionEquality.date("2026");
        GbDateTime janFirst = ExploratoryPrecisionEquality.date("2026-01-01");
        assertFalse(ExploratoryPrecisionEquality.same(year, janFirst));
        assertTrue(ExploratoryPrecisionEquality.same(janFirst, ExploratoryPrecisionEquality.date("2026-01-01")));
        assertEquals(GbDateTime.Precision.MONTH, ExploratoryPrecisionEquality.date("2026-05").precision());
        assertEquals("2026-05", ExploratoryPrecisionEquality.date("2026-05").toString());
        assertEquals(LocalDate.of(2026, 1, 1), year.value().toLocalDate());
        assertThrows(GbError.class, () -> ExploratoryPrecisionEquality.date("26"));
        assertThrows(GbError.class, () -> ExploratoryPrecisionEquality.date("2026-13-01"));
    }

    // ---- exploratory_watcher_ordering.bas
    @Test
    void watcherOrderingBaseline() throws Exception {
        GoldenTestSupport.assertStdoutAgainst(baseline("exploratory_watcher_ordering.out"),
                ExploratoryWatcherOrdering::main);
    }

    @Test
    void ewoR02SameValueAssignmentRunsNoWatcher() {
        // observed from ./gbasic: a=0 again prints nothing; a=5 runs A1 then B b=50; a=5 again prints nothing
        String out = StdoutCapture.run(() -> {
            ExploratoryWatcherOrdering.Watched v = new ExploratoryWatcherOrdering.Watched();
            v.set("a", GbNumber.integer(0));
            v.set("b", GbNumber.integer(0));
            v.watch("a", () -> {
                System.out.println("A1 a=" + v.get("a") + " b=" + v.get("b"));
                v.set("b", v.get("a").calculate(GbNumber.Operator.MULTIPLY, GbNumber.integer(10), c -> { }));
            });
            v.watch("b", () -> System.out.println("B b=" + v.get("b")));
            System.out.println("same a");
            v.set("a", GbNumber.integer(0));
            System.out.println("a=5");
            v.set("a", GbNumber.integer(5));
            System.out.println("a=5 again");
            v.set("a", GbNumber.integer(5));
        }).stdout();
        assertEquals("A1 a=0 b=0\nB b=0\nsame a\na=5\nA1 a=5 b=0\nB b=50\na=5 again\n", out);
    }

    @Test
    void ewoR03SuppressionEndsWithTheBlock() {
        ExploratoryWatcherOrdering.Watched v = new ExploratoryWatcherOrdering.Watched();
        int[] runs = {0};
        v.set("x", GbNumber.integer(0));
        v.watch("x", () -> runs[0]++);
        assertThrows(IllegalStateException.class, () -> v.without(() -> {
            v.set("x", GbNumber.integer(1));
            throw new IllegalStateException("raised inside without");
        }));
        assertEquals(1, runs[0]);
        v.set("x", GbNumber.integer(2));
        assertEquals(2, runs[0]);
    }
}
