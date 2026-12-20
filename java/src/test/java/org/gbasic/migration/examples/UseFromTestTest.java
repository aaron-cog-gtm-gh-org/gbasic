package org.gbasic.migration.examples;

import java.io.IOException;

import org.gbasic.migration.examples.libs.Tools;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UseFromTestTest {
    // UFT-V01: examples/use_from_test.bas:1-8
    @Test
    void uftV01_matchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/use_from_test.bas", UseFromTest::main);
    }

    // UFT-V02: args are bound and never read (examples/use_from_test.bas:1)
    @Test
    void uftV02_ignoresArgs() throws IOException {
        GoldenTestSupport.assertStdout("examples/use_from_test.bas", UseFromTest::main, "x", "");
    }

    // UFT-V03 (UFT-R03, UFT-R04): examples/libs/tools.bas:2-8 on the program's operands
    @Test
    void uftV03_libraryOperands() {
        assertEquals("42", org.gbasic.migration.runtime.GbPrint.format(Tools.doubleValue(GbNumber.integer(21))));
        assertEquals(GbNumber.Kind.INTEGER, ((GbNumber) Tools.doubleValue(GbNumber.integer(21))).kind());
        assertEquals("HELLO", Tools.loud("hello"));
        assertEquals("", Tools.loud(""));
    }
}
