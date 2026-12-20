package org.gbasic.migration.examples;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;

class MultilineStringParityTest {
    @Test
    void golden() throws IOException {
        assertStdout("examples/multiline_string_test.bas", MultilineStringTest::main);
    }

    @Test
    void echoR05() {
        // examples/multiline_string_test.bas:22-27
        assertEquals("", MultilineStringTest.echo(""));
        assertEquals("line one\nline two", MultilineStringTest.echo("line one\nline two"));
    }
}
