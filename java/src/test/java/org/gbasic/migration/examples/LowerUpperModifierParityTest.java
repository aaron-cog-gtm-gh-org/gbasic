package org.gbasic.migration.examples;

import java.io.IOException;

import org.junit.jupiter.api.Test;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;

class LowerUpperModifierParityTest {
    @Test
    void golden() throws IOException {
        assertStdout("examples/lower_upper_modifier_test.bas", LowerUpperModifierTest::main);
    }

    @Test
    void commandR03() {
        // examples/lower_upper_modifier_test.bas:7-9
        assertEquals("look", LowerUpperModifierTest.normalizeCommand("\t LOOK  "));
        assertEquals("look", LowerUpperModifierTest.normalizeCommand("LOOK"));
    }
}
