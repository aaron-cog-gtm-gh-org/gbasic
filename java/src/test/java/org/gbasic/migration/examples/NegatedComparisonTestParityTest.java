package org.gbasic.migration.examples;

import java.io.IOException;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.examples.NegatedComparisonTest.Operator.NOT_GREATER_OR_EQUAL;
import static org.gbasic.migration.examples.NegatedComparisonTest.Operator.NOT_LESS_OR_EQUAL;
import static org.junit.jupiter.api.Assertions.assertEquals;

class NegatedComparisonTestParityTest {
    @Test
    void v01Golden() throws IOException {
        // examples/negated_comparison_test.bas:1–38
        GoldenTestSupport.assertStdout("examples/negated_comparison_test.bas", NegatedComparisonTest::main);
    }

    @Test
    void v02LessEqualGreaterWithAndWithoutModifier() {
        // examples/negated_comparison_test.bas:1–38
        boolean[] expectedNotGe = {true, false, false};
        boolean[] expectedNotLe = {false, false, true};
        for (int left = 3; left <= 5; left++) {
            assertEquals(expectedNotGe[left - 3], NegatedComparisonTest.compare(left, NOT_GREATER_OR_EQUAL, 4));
            assertEquals(expectedNotLe[left - 3], NegatedComparisonTest.compare(left, NOT_LESS_OR_EQUAL, 4));
            assertEquals(expectedNotGe[left - 3], NegatedComparisonTest.passThrough(left, NOT_GREATER_OR_EQUAL, 4));
            assertEquals(expectedNotLe[left - 3], NegatedComparisonTest.passThrough(left, NOT_LESS_OR_EQUAL, 4));
        }
    }
}
