package org.gbasic.migration.examples;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbNumber;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.gbasic.migration.runtime.GoldenTestSupport.assertStdout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AriFundamentalsExamplesTest {
    @TempDir
    Path withoutFixtures;

    @Test
    void delV01() throws IOException {
        assertStdout("examples/ari_delinquency_test.bas", AriDelinquencyTest::main);
    }

    @Test
    void delV02() {
        assertFalse(AriDelinquencyTest.spec("").contains("using date:"));
        assertTrue(AriDelinquencyTest.spec("using date: euro_date").contains("\n            using date: euro_date\n"));
    }

    @Test
    void telV01() throws IOException {
        assertStdout("examples/ari_teller_test.bas", AriTellerTest::main);
    }

    @Test
    void telV02() {
        assertFalse(AriTellerTest.printTellerReport(List.of("unrecognized title")));
    }

    @Test
    void derV01() throws IOException {
        assertStdout("examples/fundamentals_derived_test.bas", FundamentalsDerivedTest::main);
    }

    @Test
    void serV01() throws IOException {
        assertStdout("examples/fundamentals_series_test.bas", FundamentalsSeriesTest::main);
    }

    @Test
    void derV02AndSerV02() {
        assertEquals(-1, FundamentalsSeriesTest.latestFy(Map.of("end", List.of("2025-12-31"), "fp", List.of("Q4"))));
        var frame = Map.<String, List<Object>>of("end", List.of("2024-12-31", "2024-12-31", "2025-12-31"),
                "fp", List.of("FY", "FY", "Q4"),
                "value", List.of(GbNumber.parse("-0.12345"), GbNumber.parse("0.9"), GbNumber.parse("1.5")));
        assertEquals(0, FundamentalsSeriesTest.latestFy(frame));
        assertEquals("-0.1235", FundamentalsDerivedTest.rounded(frame, "value"));
    }

    @Test
    void missingFixturesProduceLocatedDiagnosticsAndStatusOne() throws Exception {
        assertMissingFixture(AriDelinquencyTest.class, "ari_delinquency_test", "ari/delinquency.rpt", "90:3", "");
        assertMissingFixture(AriTellerTest.class, "ari_teller_test", "ari/teller_totals.rpt", "60:3", "");
        assertMissingFacts(FundamentalsDerivedTest.class, "fundamentals_derived_test", "8:5", "59:5");
        assertMissingFacts(FundamentalsSeriesTest.class, "fundamentals_series_test", "28:5", "34:5");
    }

    private void assertMissingFacts(Class<?> program, String name, String at, String caller) throws Exception {
        String source = "examples/" + name + ".bas";
        assertMissingFixture(program, name, "edgar/companyfacts_CIK0000320193.json", at,
                "  in load_facts  " + source + ":" + at + "\n  in main  " + source + ":" + caller + "\n");
    }

    private void assertMissingFixture(Class<?> program, String name, String fixture, String at, String stack)
            throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classes = Path.of(program.getProtectionDomain().getCodeSource().getLocation().toURI()).toString();
        var builder = new ProcessBuilder(java, "-cp", classes, program.getName()).directory(withoutFixtures.toFile());
        builder.environment().remove("JDK_JAVA_OPTIONS");
        var process = builder.start();
        assertEquals("", new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8));
        assertEquals("runtime error at examples/" + name + ".bas:" + at
                        + ": could not read file: examples/fixtures/" + fixture + " (No such file or directory)\n" + stack,
                new String(process.getErrorStream().readAllBytes(), StandardCharsets.UTF_8));
        assertEquals(1, process.waitFor());
    }
}
