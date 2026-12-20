package org.gbasic.migration.examples;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.StdoutCapture;
import org.junit.jupiter.api.Test;

/** The three ports with tracked goldens, compared byte for byte against the unchanged .out files. */
class GoldenExamplesTest {
    @Test
    void encodeRoundtripGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/encode_roundtrip_test.bas", EncodeRoundtripTest::main);
    }

    @Test
    void jsonStrictGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/json_strict_test.bas", JsonStrictTest::main);
    }

    @Test
    void jsonStrictDoesNotDependOnTheClock() {
        Clock fixed = Clock.fixed(Instant.parse("2027-01-02T03:04:05Z"), ZoneOffset.UTC);
        String a = StdoutCapture.run(() -> JsonStrictTest.run(fixed)).stdout();
        String b = StdoutCapture.run(() -> JsonStrictTest.run(Clock.systemUTC())).stdout();
        assertEquals(a, b);
        assertEquals("x", JsonStrictTest.helper("x"));
    }

    @Test
    void serializationGolden() throws Exception {
        GoldenTestSupport.assertStdout("examples/serialization_test.bas", SerializationTest::main);
    }
}
