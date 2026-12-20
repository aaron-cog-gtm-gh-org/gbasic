package org.gbasic.migration.examples;

import static org.gbasic.migration.examples.ControlFlowTestSupport.stdout;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

/** Source: examples/gosub_test.gb; oracle: examples/gosub_test.out; spec: docs/specs/gosub_test.md. */
class GosubTestTest {
    @Test
    void golden() throws Exception {
        GoldenTestSupport.assertStdout("examples/gosub_test.gb", GosubTest::main);
    }

    @Test
    void v01GosubsReturnInOrder() { // GOSUB-R01..R03, :1-13
        boolean[] result = new boolean[1];
        assertEquals("setup\nfinish\n", stdout(() -> result[0] = GosubTest.process()));
        assertEquals(true, result[0]);
    }
}
