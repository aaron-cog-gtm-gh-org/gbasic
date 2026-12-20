package org.gbasic.migration.examples;

import java.io.IOException;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class KeywordStabilityTestTest {
    // KST-V01: examples/keyword_stability_test.bas:1-47
    @Test
    void kstV01_matchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/keyword_stability_test.bas", KeywordStabilityTest::main);
    }

    // KST-V02: no warnings on stderr
    @Test
    void kstV02_quietStderr() {
        WaveOwnershipStreams run = WaveOwnershipStreams.capture((o, e) -> {
            KeywordStabilityTest.run(o, e);
            return 0;
        });
        assertEquals("15\n2026-05-31\n2026-05-18\nok\nworks\n3\n2\n", run.out());
        assertEquals("", run.err());
    }

    // KST-V03 (KST-R07): the `loop:` / `goto loop` counted loop stops at 2 with an exact integer
    @Test
    void kstV03_countsToTwo() {
        GbNumber two = KeywordStabilityTest.countsToTwo(System.err);
        assertEquals("2", org.gbasic.migration.runtime.GbPrint.format(two));
        assertEquals(GbNumber.Kind.INTEGER, two.kind());
    }
}
