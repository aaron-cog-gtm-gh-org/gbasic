package org.gbasic.migration.examples;

import java.io.IOException;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GbRuntimeException;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoadTestTest {
    // examples/load_test.bas:1-21
    @Test
    void ltV01_matchesGoldenWithEmptyArgs() throws IOException {
        GoldenTestSupport.assertStdout("examples/load_test.bas", LoadTest::main);
    }

    // examples/load_test.bas:13-21
    @Test
    void ltV02_ignoresCommandLineArgs() throws IOException {
        GoldenTestSupport.assertStdout("examples/load_test.bas", LoadTest::main, "unused", "");
    }

    // examples/load_test.bas:7-11,19
    @Test
    void ltV03_localModifierHandlesEmptyAndRejectsNonText() {
        assertEquals("", LoadTest.TextLibrary.shout(""));
        GbRuntimeException error = assertThrows(GbRuntimeException.class,
                () -> LoadTest.TextLibrary.shout(GbNumber.integer(42)));
        assertEquals(1003, error.code());
        assertEquals("upper expects a string", error.getMessage());
    }
}
