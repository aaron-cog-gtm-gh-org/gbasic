package org.gbasic.migration.examples;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

/** Source: examples/for_range_test.bas; oracle: examples/for_range_test.out; spec: docs/specs/for_range_test.md. */
class ForRangeTestTest {
    @Test
    void golden() throws Exception {
        GoldenTestSupport.assertStdout("examples/for_range_test.bas", ForRangeTest::main);
    }

    @Test
    void v01InclusiveAndDirection() { // FORRANGE-R01..R03
        assertEquals("1 2 3 4 5 ", ForRangeTest.range(1, 5, 1));
        assertEquals("0 2 4 6 8 10 ", ForRangeTest.range(0, 10, 2));
        assertEquals("0 3 6 9 ", ForRangeTest.range(0, 10, 3));
        assertEquals("5 4 3 2 1 ", ForRangeTest.range(5, 1, -1));
        assertEquals("", ForRangeTest.range(1, 5, -1));
    }

    @Test
    void v02ExactFractionalStep() { // FORRANGE-R04, :35-38
        assertEquals("0 0.25 0.5 0.75 1 ", ForRangeTest.fractional());
    }

    @Test
    void v03PassedLimitNeverRuns() { // FORRANGE-R05, :43-46
        assertEquals("no", ForRangeTest.ran(5, 1));
        assertEquals("yes", ForRangeTest.ran(1, 1));
    }

    @Test
    void v04BoundsReadOnceAndCounterAfter() { // FORRANGE-R06, R07
        assertEquals("1 2 3 ", ForRangeTest.limitFixed(3));
        assertEquals(3, ForRangeTest.counterAfter(1, 3));
    }

    @Test
    void v05BreakContinueNestedEach() { // FORRANGE-R08..R11
        assertEquals("1 2 4 5 ", ForRangeTest.breakContinue());
        assertEquals(6, ForRangeTest.nestedTotal(3));
        assertEquals(0, ForRangeTest.nestedTotal(0));
        assertEquals("1 2 3 4 ", ForRangeTest.range(2 - 1, 2 * 2, 1));
        assertEquals("10 20 30 ", ForRangeTest.forEach(List.of(10L, 20L, 30L)));
    }

    @Test
    void warning2112IsNotSilentlyDropped() {
        assertThrows(IllegalStateException.class, () -> ForRangeTest.UNREACHABLE_WARNING.accept(2112));
    }
}
