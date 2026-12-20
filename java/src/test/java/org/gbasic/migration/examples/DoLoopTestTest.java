package org.gbasic.migration.examples;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

/** Source: examples/do_loop_test.bas; oracle: examples/do_loop_test.out; spec: docs/specs/do_loop_test.md. */
class DoLoopTestTest {
    @Test
    void golden() throws Exception { // DOLOOP-R01..R08
        GoldenTestSupport.assertStdout("examples/do_loop_test.bas", DoLoopTest::main);
    }

    @Test
    void v06ContinueSkipsAndBreakLeaves() { // DOLOOP-R06, :64-75
        assertEquals("1 3 4 ", DoLoopTest.breakContinue());
    }
}
