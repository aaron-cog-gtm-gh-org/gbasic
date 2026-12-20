package org.gbasic.migration.examples;

import static org.gbasic.migration.examples.ControlFlowTestSupport.stdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

/** Source: examples/else_if_test.bas; oracle: examples/else_if_test.out; spec: docs/specs/else_if_test.md. */
class ElseIfTestTest {
    @Test
    void golden() throws Exception {
        GoldenTestSupport.assertStdout("examples/else_if_test.bas", ElseIfTest::main);
    }

    @Test
    void v01CheckMatchAndMismatch() { // ELSEIF-R01, R02, :19-26
        boolean[] result = new boolean[1];
        assertEquals("ok   x\n", stdout(() -> result[0] = ElseIfTest.check("x", "a", "a")));
        assertTrue(result[0]);
        assertEquals("MISMATCH x: expected 'a', got 'A'\n",
                stdout(() -> result[0] = ElseIfTest.check("x", "a", "A")));
        assertFalse(result[0]);
    }

    @Test
    void v02EveryRung() { // ELSEIF-R03..R09
        assertEquals("newline", ElseIfTest.classify("n"));
        assertEquals("tab", ElseIfTest.classify("t"));
        assertEquals("return", ElseIfTest.classify("r"));
        assertEquals("literal", ElseIfTest.classify("q"));
        assertEquals("one", ElseIfTest.noElse(1));
        assertEquals("two", ElseIfTest.noElse(2));
        assertEquals("none", ElseIfTest.noElse(9));
        assertEquals("one", ElseIfTest.inlineChain(1));
        assertEquals("two", ElseIfTest.inlineChain(2));
        assertEquals("many", ElseIfTest.inlineChain(5));
        assertEquals("one", ElseIfTest.mixed(1));
        assertEquals("two", ElseIfTest.mixed(2));
        assertEquals("other", ElseIfTest.mixed(3));
        assertEquals("one", ElseIfTest.nested(1));
        assertEquals("two", ElseIfTest.nested(2));
        assertEquals("many", ElseIfTest.nested(7));
        assertEquals("newline", ElseIfTest.considered("n"));
        assertEquals("tab", ElseIfTest.considered("t"));
        assertEquals("literal", ElseIfTest.considered("z"));
        assertEquals("11", ElseIfTest.grid(1, 1));
        assertEquals("12", ElseIfTest.grid(1, 2));
        assertEquals("1x", ElseIfTest.grid(1, 9));
        assertEquals("2x", ElseIfTest.grid(2, 1));
        assertEquals("xx", ElseIfTest.grid(3, 3));
    }
}
