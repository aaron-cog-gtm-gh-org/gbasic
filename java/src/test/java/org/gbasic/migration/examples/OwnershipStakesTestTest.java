package org.gbasic.migration.examples;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class OwnershipStakesTestTest {
    private static final Path REPO = Path.of(System.getProperty("gbasic.repo.root"));

    @TempDir
    Path cwd;

    // OST-V01: examples/ownership_stakes_test.bas:12-53
    @Test
    void ostV01_matchesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/ownership_stakes_test.bas", OwnershipStakesTest::main);
    }

    // OST-V02: stdout, empty stderr and exit 0 from the repository root, as the native run.
    @Test
    void ostV02_repositoryRootRunIsQuiet() throws IOException {
        WaveOwnershipStreams run = WaveOwnershipStreams.capture((o, e) -> OwnershipStakesTest.run(REPO, o, e));
        assertEquals(Files.readString(REPO.resolve("examples/ownership_stakes_test.out")), run.out());
        assertEquals("", run.err());
        assertEquals(0, run.status());
    }

    // OST-V03 (OST-R11): native from another directory fails at ownership.bas:227 before any print.
    @Test
    void ostV03_missingFixtureIsNativeRuntimeError() {
        WaveOwnershipStreams run = WaveOwnershipStreams.capture((o, e) -> OwnershipStakesTest.run(cwd, o, e));
        assertEquals("", run.out());
        assertEquals("runtime error at examples/../stdlib/ownership.bas:227:9: xml: failed to load external entity"
                + " \"examples/fixtures/edgar/sc13g_trinity_novus_sample.xml\"\n", run.err());
        assertEquals(1, run.status());
    }

    // OST-V04 (OST-R03): no headerData/submissionType -> stdlib/ownership.bas:229-231.
    @Test
    void ostV04_unstructuredFilingRefused() throws IOException {
        fixture("<?xml version=\"1.0\"?><edgarSubmission><formData/></edgarSubmission>\n");
        WaveOwnershipStreams run = WaveOwnershipStreams.capture((o, e) -> OwnershipStakesTest.run(cwd, o, e));
        assertEquals("", run.out());
        assertEquals("runtime error at examples/../stdlib/ownership.bas:230:13: ownership.stake: not a structured"
                + " 13D/13G filing (no headerData/submissionType; pre-2025 text filings are out of scope)\n",
                run.err());
        assertEquals(1, run.status());
    }

    // OST-V05 (OST-R04): a submissionType that is neither 13D nor 13G -> stdlib/ownership.bas:234-236.
    @Test
    void ostV05_otherFormRefused() throws IOException {
        fixture("<?xml version=\"1.0\"?><edgarSubmission><headerData><submissionType>13F-HR</submissionType>"
                + "</headerData></edgarSubmission>\n");
        WaveOwnershipStreams run = WaveOwnershipStreams.capture((o, e) -> OwnershipStakesTest.run(cwd, o, e));
        assertEquals("runtime error at examples/../stdlib/ownership.bas:235:13: ownership.stake: submissionType"
                + " '13F-HR' is not a Schedule 13D or 13G\n", run.err());
        assertEquals(1, run.status());
    }

    // OST-V06 (OST-R12): malformed XML is a located runtime error, not a stack trace; parser wording differs.
    @Test
    void ostV06_malformedXmlIsLocatedError() throws IOException {
        fixture("<edgarSubmission><headerData>\n");
        WaveOwnershipStreams run = WaveOwnershipStreams.capture((o, e) -> OwnershipStakesTest.run(cwd, o, e));
        assertEquals("", run.out());
        assertTrue(run.err().startsWith("runtime error at examples/../stdlib/ownership.bas:227:9: "), run.err());
        assertEquals(1, run.err().lines().count());
        assertFalse(run.err().contains("Exception"), run.err());
        assertEquals(1, run.status());
    }

    // OST-V07 (OST-R07): the synthetic records are exact decimals ahead of the stakes() sort.
    @Test
    void ostV07_syntheticRecordsKeepExactPercents() {
        Map<String, Object> g = OwnershipStakesTest.syntheticPassive();
        Map<String, Object> d = OwnershipStakesTest.syntheticActivist();
        assertEquals(GbNumber.Kind.DECIMAL, ((GbNumber) g.get("percent")).kind());
        assertEquals(0, ((GbNumber) d.get("percent")).exactValue().compareTo(new java.math.BigDecimal("8.2")));
        assertEquals("Rivendell Capital LP", g.get("filer"));
        assertEquals(false, d.get("amended"));
    }

    private void fixture(String xml) throws IOException {
        Path dir = Files.createDirectories(cwd.resolve("examples/fixtures/edgar"));
        Files.writeString(dir.resolve("sc13g_trinity_novus_sample.xml"), xml, StandardCharsets.UTF_8);
        Files.copy(REPO.resolve(OwnershipStakesTest.D_FIXTURE), dir.resolve("sc13d_trinity_perceptive_sample.xml"));
    }
}
