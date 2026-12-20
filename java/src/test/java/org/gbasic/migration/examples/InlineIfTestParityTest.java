package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InlineIfTestParityTest {
    @Test
    void v01Golden() throws IOException {
        // examples/inline_if_test.bas:1–74
        GoldenTestSupport.assertStdout("examples/inline_if_test.bas", InlineIfTest::main);
    }

    @Test
    void v02InlineReturnAndGotoBranches() {
        // examples/inline_if_test.bas:31–47
        assertEquals("yes", InlineIfTest.choose(true));
        assertEquals("no", InlineIfTest.choose(false));
        assertEquals("inline goto", InlineIfTest.jump(true));
        assertEquals("bad", InlineIfTest.jump(false));
    }

    @Test
    void v03GosubResumesAndWhileSkipsIterations() {
        // examples/inline_if_test.bas:49–66
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals("subroutine done", InlineIfTest.runSubroutine(out));
            assertEquals("inline gosub\n", bytes.toString(StandardCharsets.UTF_8));
            bytes.reset();
            InlineIfTest.loop(out);
            assertEquals("loop 1\nloop 3\n", bytes.toString(StandardCharsets.UTF_8));
        }
    }
}
