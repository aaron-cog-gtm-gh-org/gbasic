package org.gbasic.migration.examples;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WhileBreakContinueTestParityTest {
    @Test
    void v01Golden() throws IOException {
        // examples/while_break_continue_test.bas:1–31
        GoldenTestSupport.assertStdout("examples/while_break_continue_test.bas", WhileBreakContinueTest::main);
    }

    @Test
    void v02BreakContinueAndNestedElseTraces() {
        // examples/while_break_continue_test.bas:1–31
        List<Integer> visits = new ArrayList<>();
        WhileBreakContinueTest.breakBeforeIncrement(visits::add);
        assertEquals(List.of(0, 1, 2), visits);

        visits.clear();
        WhileBreakContinueTest.continueAfterIncrement(visits::add);
        assertEquals(List.of(1, 2, 4, 5), visits);

        visits.clear();
        WhileBreakContinueTest.nestedFlow(visits::add);
        assertEquals(List.of(2, 3), visits);
    }
}
