package org.gbasic.migration.examples;

import java.io.IOException;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbPrint;
import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;

class QuoteParityTest {
    @Test
    void golden() throws IOException {
        assertStdout("examples/quote_test.bas", QuoteTest::main);
    }

    @Test
    void escapesR02R04() {
        // examples/quote_test.bas:5-18
        assertEquals("carriage\rreturn", QuoteTest.decodeStringLiteral("\"carriage\\rreturn\""));
        assertEquals("already has \\n text",
                QuoteTest.decodeStringLiteral("\"already has \\\\n text\""));
        assertEquals("round\ntrip \"ok\" \\ done",
                QuoteTest.decodeStringLiteral("\"round\\ntrip \\\"ok\\\" \\\\ done\""));
    }

    @Test
    void scalarsR01R05() {
        // examples/quote_test.bas:4,20-22
        assertEquals("\"\"", GbPrint.quoteScalar(""));
        assertEquals("\"42\"", GbPrint.quoteScalar(GbNumber.integer(42)));
        assertEquals("\"true\"", GbPrint.quoteScalar(true));
        assertEquals("\"nothing\"", GbPrint.quoteScalar(GbPrint.Missing.NOTHING));
    }
}
