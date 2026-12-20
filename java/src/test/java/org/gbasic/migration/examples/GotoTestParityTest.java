package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GotoTestParityTest {
    @Test
    void v02Golden() throws IOException {
        // examples/goto_test.gb:1–10
        var stderr = new ByteArrayOutputStream();
        var previous = System.err;
        try (var capture = new PrintStream(stderr, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            GoldenTestSupport.assertStdout("examples/goto_test.gb", GotoTest::main);
        } finally {
            System.setErr(previous);
        }
        assertEquals("note: local function 'normalize' has the same name as a built-in; "
                        + "unqualified calls in this file use this function at examples/goto_test.gb:1:1 [2102]\n",
                stderr.toString(StandardCharsets.UTF_8));
    }

    @Test
    void v01NegativeZeroAndPositive() {
        // examples/goto_test.gb:1–7
        assertEquals(0, GotoTest.normalize(-3));
        assertEquals(0, GotoTest.normalize(0));
        assertEquals(5, GotoTest.normalize(5));
    }
}
