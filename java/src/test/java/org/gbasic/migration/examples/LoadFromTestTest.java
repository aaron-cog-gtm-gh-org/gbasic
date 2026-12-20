package org.gbasic.migration.examples;

import java.io.IOException;

import org.gbasic.migration.examples.libs.Tools;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoadFromTestTest {
    // LFT-V01: examples/load_from_test.bas:1-8
    @Test
    void lftV01_matchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/load_from_test.bas", LoadFromTest::main);
    }

    // LFT-V02: args are bound and never read (examples/load_from_test.bas:1)
    @Test
    void lftV02_ignoresArgs() throws IOException {
        GoldenTestSupport.assertStdout("examples/load_from_test.bas", LoadFromTest::main, "x", "");
    }

    // LFT-V03 (LFT-R03, LFT-R04): examples/libs/tools.bas:2-8 on the program's operands
    @Test
    void lftV03_libraryOperands() {
        assertEquals("42", org.gbasic.migration.runtime.GbPrint.format(Tools.doubleValue(GbNumber.integer(21))));
        assertEquals(GbNumber.Kind.INTEGER, ((GbNumber) Tools.doubleValue(GbNumber.integer(21))).kind());
        assertEquals("HELLO", Tools.loud("hello"));
        assertEquals("", Tools.loud(""));
    }
}
