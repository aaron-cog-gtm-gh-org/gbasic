package org.gbasic.migration.examples;

import java.io.IOException;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StringHelpersParityTest {
    @Test
    void golden() throws IOException {
        assertStdout("examples/string_helpers_test.bas", StringHelpersTest::main);
    }

    @Test
    void replaceR01R02() {
        // examples/string_helpers_test.bas:1-3
        assertEquals("xxa", StringHelpersTest.replaceLiteral("aaaaa", "aa", "x"));
        assertEquals("abc", StringHelpersTest.replaceLiteral("abc", "x", "y"));
        assertThrows(IllegalArgumentException.class, () -> StringHelpersTest.replaceLiteral("abc", "", "y"));
    }

    @Test
    void affixesR03R04() {
        // examples/string_helpers_test.bas:4-9
        assertEquals("true\nfalse\ntrue\ntrue\nfalse\ntrue\n", stdoutFor(StringHelpersTest::printAffixes));
    }

    @Test
    void repeatR05R06() {
        // examples/string_helpers_test.bas:10-12
        assertEquals("hahaha\nx\n\n", stdoutFor(StringHelpersTest::printRepeats));
    }

    private static String stdoutFor(Consumer<PrintStream> operation) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, false, StandardCharsets.UTF_8)) {
            operation.accept(out);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
