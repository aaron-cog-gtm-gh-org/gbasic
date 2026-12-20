package org.gbasic.migration.examples;

import static org.gbasic.migration.examples.ControlFlowTestSupport.stdout;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

/** Source: examples/for_each_test.bas; oracle: examples/for_each_test.out; spec: docs/specs/for_each_test.md. */
class ForEachTestTest {
    @Test
    void golden() throws Exception {
        GoldenTestSupport.assertStdout("examples/for_each_test.bas", ForEachTest::main);
    }

    @Test
    void v03ContinueAndBreak() { // FOREACH-R04, :28-36
        assertEquals("Number: 1\nNumber: 2\nNumber: 4\n",
                stdout(() -> ForEachTest.printNumbers(List.of(1L, 2L, 3L, 4L, 5L))));
        assertEquals("Number: 4\nNumber: 6\n", stdout(() -> ForEachTest.printNumbers(List.of(4L, 3L, 6L))));
        assertEquals("", stdout(() -> ForEachTest.printNumbers(List.of(5L, 1L))));
    }
}
