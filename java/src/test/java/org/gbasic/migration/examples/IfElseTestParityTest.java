package org.gbasic.migration.examples;

import java.io.IOException;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class IfElseTestParityTest {
    @Test
    void v01Golden() throws IOException {
        // examples/if_else_test.bas:1–32
        GoldenTestSupport.assertStdout("examples/if_else_test.bas", IfElseTest::main);
    }

    @Test
    void v02NestedBranches() {
        // examples/if_else_test.bas:13–32
        for (long x : new long[]{0, 1, 3}) {
            assertEquals("bad", IfElseTest.nestedThen(x));
            assertEquals("bad", IfElseTest.nestedElse(x));
        }
        assertEquals("nested true", IfElseTest.nestedThen(2));
        assertEquals("nested else", IfElseTest.nestedElse(2));
    }
}
