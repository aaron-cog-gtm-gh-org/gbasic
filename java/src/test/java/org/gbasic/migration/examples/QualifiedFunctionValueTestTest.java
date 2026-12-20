package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.gbasic.migration.runtime.GbFunction;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QualifiedFunctionValueTestTest {
    // QFV-V01: examples/qualified_function_value_test.bas:13-69
    @Test
    void qfvV01_matchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/qualified_function_value_test.bas",
                QualifiedFunctionValueTest::main);
    }

    // QFV-V02 (QFV-R02): check() prints the ok line and returns true on equality
    @Test
    void qfvV02_checkOk() {
        StringBuilder out = new StringBuilder();
        assertTrue(capture(out, p -> QualifiedFunctionValueTest.check(p, "lbl", "a", "a")));
        assertEquals("ok   lbl\n", out.toString());
    }

    // QFV-V03 (QFV-R03): the MISMATCH branch quotes string() of both sides and returns false
    @Test
    void qfvV03_checkMismatch() {
        StringBuilder out = new StringBuilder();
        assertFalse(capture(out, p -> QualifiedFunctionValueTest.check(p, "lbl", "tick 1", GbNumber.integer(1))));
        assertEquals("MISMATCH lbl: expected 'tick 1', got '1'\n", out.toString());
    }

    // QFV-V04 (QFV-R05, QFV-R06): the qualified value keeps its library and calls through
    @Test
    void qfvV04_qualifiedValue() {
        GbFunction f = QualifiedFunctionValueTest.TICK;
        assertEquals("function", f.type());
        assertEquals("heartbeat", f.name().library());
        assertEquals("tick 2", f.invoke(GbNumber.integer(2)));
        assertEquals("heartbeat", QualifiedFunctionValueTest.LABEL.invoke());
        assertEquals("tick 10/tick 20", QualifiedFunctionValueTest.runTwice(f));
    }

    private static boolean capture(StringBuilder sink, java.util.function.Predicate<PrintStream> body) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        boolean result;
        try (PrintStream p = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            result = body.test(p);
        }
        sink.append(bytes.toString(StandardCharsets.UTF_8));
        return result;
    }
}
