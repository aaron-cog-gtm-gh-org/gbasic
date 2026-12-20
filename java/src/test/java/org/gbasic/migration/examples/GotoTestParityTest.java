package org.gbasic.migration.examples;

import java.io.IOException;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GotoTestParityTest {
    @Test
    void v02Golden() throws IOException {
        // examples/goto_test.gb:1–10
        GoldenTestSupport.assertStdout("examples/goto_test.gb", GotoTest::main);
    }

    @Test
    void v01NegativeZeroAndPositive() {
        // examples/goto_test.gb:1–7
        assertEquals(0, GotoTest.normalize(-3));
        assertEquals(0, GotoTest.normalize(0));
        assertEquals(5, GotoTest.normalize(5));
    }
}
