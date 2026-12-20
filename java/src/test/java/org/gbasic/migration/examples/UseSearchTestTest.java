package org.gbasic.migration.examples;

import java.io.IOException;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UseSearchTestTest {
    // UST-V01: examples/use_search_test.bas:1-5
    @Test
    void ustV01_matchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/use_search_test.bas", UseSearchTest::main);
    }

    // UST-V02 (UST-R01, UST-R02): native warning 2103 on stderr, sum on stdout, exit 0
    @Test
    void ustV02_warns2103OnStderr() {
        WaveOwnershipStreams run = WaveOwnershipStreams.capture((o, e) -> {
            UseSearchTest.run(o, e);
            return 0;
        });
        assertEquals("15\n", run.out());
        assertEquals("warning: library 'math' resolved to examples/library_test.bas; ALSO FOUND and not used:"
                + " examples/use_test.bas at examples/use_search_test.bas:2:5 [2103]\n", run.err());
    }
}
