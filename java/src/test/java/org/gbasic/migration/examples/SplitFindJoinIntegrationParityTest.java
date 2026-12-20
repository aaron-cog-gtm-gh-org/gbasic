package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SplitFindJoinIntegrationParityTest {
    @Test
    void golden() throws IOException {
        assertStdout("examples/split_find_join_integration_test.bas", SplitFindJoinIntegrationTest::main);
    }

    @Test
    void hitAtZeroR02() {
        // examples/split_find_join_integration_test.bas:1-4
        assertEquals("banana, apple, banana\n", stdoutFor("banana apple banana", "banana"));
    }

    @Test
    void missR03() {
        // examples/split_find_join_integration_test.bas:1-4
        assertEquals("", stdoutFor("apple orange", "banana"));
    }

    private static String stdoutFor(String text, String target) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, false, StandardCharsets.UTF_8)) {
            SplitFindJoinIntegrationTest.printIfFound(out, text, target);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
