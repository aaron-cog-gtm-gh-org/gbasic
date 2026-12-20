package org.gbasic.migration.examples;

import static org.gbasic.migration.examples.ControlFlowTestSupport.stdout;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

/** Source: examples/consider_test.bas; oracle: examples/consider_test.out; spec: docs/specs/consider_test.md. */
class ConsiderTestTest {
    @Test
    void golden() throws Exception {
        GoldenTestSupport.assertStdout("examples/consider_test.bas", ConsiderTest::main);
    }

    @Test
    void v01CommandArmsAndElse() { // CONSIDER-R01..R03, :2-9
        assertEquals("look\n", stdout(() -> ConsiderTest.considerCommand("look")));
        assertEquals("inventory\n", stdout(() -> ConsiderTest.considerCommand("inventory")));
        assertEquals("unknown\n", stdout(() -> ConsiderTest.considerCommand("dance")));
        assertEquals("unknown\n", stdout(() -> ConsiderTest.considerCommand("LOOK"))); // case-sensitive
    }

    @Test
    void v02FirstMatchingArmOnly() { // CONSIDER-R04, :32-39
        assertEquals("first\n", stdout(() -> ConsiderTest.considerSame("same")));
        assertEquals("none\n", stdout(() -> ConsiderTest.considerSame("other")));
    }

    @Test
    void v03BreakLeavesConsiderOnly() { // CONSIDER-R05, :42-49
        assertEquals("before break\n", stdout(() -> ConsiderTest.considerStop("stop")));
        assertEquals("not stop\n", stdout(() -> ConsiderTest.considerStop("go")));
    }

    @Test
    void v04BreakInsideWhileKeepsLooping() { // CONSIDER-R06, :52-64
        assertEquals("zero\n", stdout(() -> ConsiderTest.considerLoopValue(0)));
        assertEquals("other\n", stdout(() -> ConsiderTest.considerLoopValue(1)));
    }

    @Test
    void v05NumericSubject() { // CONSIDER-R07, :67-74
        assertEquals("one\n", stdout(() -> ConsiderTest.considerChoice(1)));
        assertEquals("two\n", stdout(() -> ConsiderTest.considerChoice(2)));
        assertEquals("number unknown\n", stdout(() -> ConsiderTest.considerChoice(3)));
    }

    @Test
    void v06BooleanSubjectWithoutElse() { // CONSIDER-R08, :77-82
        assertEquals("true\n", stdout(() -> ConsiderTest.considerFlag(true)));
        assertEquals("false\n", stdout(() -> ConsiderTest.considerFlag(false)));
    }
}
