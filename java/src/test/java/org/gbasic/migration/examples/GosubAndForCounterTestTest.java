package org.gbasic.migration.examples;

import static org.gbasic.migration.examples.ControlFlowTestSupport.stdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

/**
 * Source: examples/gosub_and_for_counter_test.bas; oracle: examples/gosub_and_for_counter_test.out;
 * spec: docs/specs/gosub_and_for_counter_test.md.
 */
class GosubAndForCounterTestTest {
    @Test
    void golden() throws Exception {
        GoldenTestSupport.assertStdout("examples/gosub_and_for_counter_test.bas", GosubAndForCounterTest::main);
    }

    @Test
    void v01GosubComesBackInsideBlocks() { // GOSUBFOR-R01..R03
        assertEquals("in s\ninside the if, after the gosub\nafter the if\n",
                stdout(() -> GosubAndForCounterTest.inIf()));
        assertEquals("pass 1\npass 2\npass 3\n", stdout(() -> assertEquals(3, GosubAndForCounterTest.inWhile())));
        assertEquals(6, GosubAndForCounterTest.inFor());
    }

    @Test
    void v02SubroutineEndsTheFunction() { // GOSUBFOR-R04..R06
        assertEquals("", stdout(() -> assertEquals(42L, GosubAndForCounterTest.returnsValue())));
        assertEquals(111, GosubAndForCounterTest.goesTo());
        assertEquals("in tail\n",
                stdout(() -> assertEquals(GbPrint.Missing.NOTHING, GosubAndForCounterTest.runsOff())));
    }

    @Test
    void v03BreakInSubroutineIsRefused() { // GOSUBFOR-R07, :86-97
        assertEquals("pass 1 refused: break outside loop\npass 2 refused: break outside loop\n",
                stdout(() -> assertEquals(2, new GosubAndForCounterTest().breaks())));
        GbError e = assertThrows(GbError.class, () -> GosubAndForCounterTest.breakOutsideLoop(96, 5));
        assertEquals("invalid control flow", e.source());
        assertEquals(1003, e.code());
    }

    @Test
    void v04CounterAssignmentsMoveTheLoop() { // GOSUBFOR-R08..R11
        assertEquals("4\n8\n12\n", stdout(() -> assertEquals(12, GosubAndForCounterTest.skipAhead())));
        assertEquals(5, GosubAndForCounterTest.goBack());
        assertEquals("10\n9\n3\n2\n1\n", stdout(() -> assertEquals(1, GosubAndForCounterTest.down())));
        assertEquals("0\n0.25\n0.625\n0.875\n",
                stdout(() -> assertEquals(true, GosubAndForCounterTest.decimal())));
    }

    @Test
    void v05TextCounterRefusedAtTheStep() { // GOSUBFOR-R12, :144-153
        assertEquals("refused: the for counter i must stay a number, and the loop's body made it string\n",
                stdout(() -> assertEquals(0, new GosubAndForCounterTest().toText())));
        GbError e = assertThrows(GbError.class, () -> GosubAndForCounterTest.numericCounter("i", "two", 146, 5));
        assertEquals("invalid operation", e.source());
        assertEquals(1003, e.code());
        assertEquals(146, e.line());
        assertEquals(5, e.column());
        assertEquals(7L, GosubAndForCounterTest.numericCounter("i", 7L, 146, 5));
        assertThrows(IllegalArgumentException.class,
                () -> GosubAndForCounterTest.numericCounter("i", true, 146, 5));
        assertThrows(IllegalStateException.class, () -> GosubAndForCounterTest.UNREACHABLE_WARNING.accept(2112));
    }
}
