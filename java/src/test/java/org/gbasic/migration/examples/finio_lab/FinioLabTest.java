package org.gbasic.migration.examples.finio_lab;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.runtime.StdoutCapture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * make_nacha.bas and provenance_cost.bas. No tracked golden exists: every
 * baseline under src/test/resources/baselines/finio_lab (stdout and the
 * written file) was captured from ./gbasic on the unchanged sources.
 */
class FinioLabTest {
    private static final Path BASE = Path.of("src/test/resources/baselines/finio_lab").toAbsolutePath();

    @TempDir
    Path dir;

    private static String text(String name) throws Exception {
        return Files.readString(BASE.resolve(name));
    }

    // ---- MakeNacha
    @Test
    void mnV01ThreeRecordsFileAndStdout() throws Exception {
        GoldenTestSupport.assertStdoutAgainst(BASE.resolve("make_nacha_3.out"), a -> MakeNacha.run(a, dir), "3", "n.txt");
        assertArrayEquals(Files.readAllBytes(BASE.resolve("nacha_3.txt")), Files.readAllBytes(dir.resolve("n.txt")));
    }

    @Test
    void mnV02DefaultsThousandRecordsToNachaTxt() throws Exception {
        GoldenTestSupport.assertStdoutAgainst(BASE.resolve("make_nacha_default.out"), a -> MakeNacha.run(a, dir));
        String want = text("nacha_default.sha256").split(" ")[0];
        byte[] got = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(dir.resolve("nacha.txt")));
        assertEquals(want, HexFormat.of().formatHex(got));
    }

    @Test
    void mnV03ZeroRecords() throws Exception {
        GoldenTestSupport.assertStdoutAgainst(BASE.resolve("make_nacha_0.out"), a -> MakeNacha.run(a, dir), "0", "z.txt");
        assertArrayEquals(Files.readAllBytes(BASE.resolve("nacha_0.txt")), Files.readAllBytes(dir.resolve("z.txt")));
    }

    @Test
    void mnV04FractionalCountLoopsToCeilingAndPrintsAsGiven() throws Exception {
        GoldenTestSupport.assertStdoutAgainst(BASE.resolve("make_nacha_2_5.out"), a -> MakeNacha.run(a, dir), "2.5", "f.txt");
        assertArrayEquals(Files.readAllBytes(BASE.resolve("nacha_2_5.txt")), Files.readAllBytes(dir.resolve("f.txt")));
    }

    @Test
    void mnV05NonNumericCountRaisesBeforeWriting() {
        StdoutCapture.Result r = StdoutCapture.run(() -> MakeNacha.run(new String[] {"abc", "x.txt"}, dir));
        assertInstanceOf(GbError.class, r.raised());
        assertEquals("number conversion failed: invalid numeric string", r.raised().getMessage());
        assertEquals("", r.stdout());
        assertTrue(Files.notExists(dir.resolve("x.txt")));
    }

    @Test
    void mnV06UnwritablePathRaises() {
        StdoutCapture.Result r = StdoutCapture.run(() -> MakeNacha.run(new String[] {"1", "missing/dir/x.txt"}, dir));
        assertInstanceOf(GbError.class, r.raised());
        assertTrue(r.raised().getMessage().startsWith("could not write file: missing/dir/x.txt ("));
    }

    @Test
    void mnR02EntryLayoutIs94CharactersInElevenFields() throws Exception {
        String e = MakeNacha.entry(2);
        assertEquals(94, e.length());
        assertEquals(Files.readString(BASE.resolve("nacha_3.txt")).split("\n")[4], e);
        assertEquals("ACCT000000002    ", e.substring(12, 29));
        assertEquals("0000125074", e.substring(29, 39));
        assertEquals("021000021000003", e.substring(79));
        assertEquals("abc", MakeNacha.pad("abcdef", 3));
        assertEquals("ab ", MakeNacha.pad("ab", 3));
        assertEquals("456", MakeNacha.right("123456", 3, "0"));
        assertEquals("0012", MakeNacha.right("12", 4, "0"));
        List<String> lines = MakeNacha.lines(GbNumber.integer(1));
        assertEquals(5, lines.size());
        assertEquals("82200000000001", lines.get(3).trim());
    }

    // ---- ProvenanceCost
    @Test
    void pcV01EachModeOnThreeRecordsFiftyQueries() throws Exception {
        for (String mode : List.of("per_value", "per_record", "on_demand")) {
            GoldenTestSupport.assertStdoutAgainst(BASE.resolve("provenance_" + mode + "_3_50.out"),
                    a -> ProvenanceCost.run(a, dir), mode, BASE.resolve("nacha_3.txt").toString(), "50");
        }
    }

    @Test
    void pcV02EachModeOnTheDefaultThousandRecords() throws Exception {
        MakeNacha.run(new String[] {}, dir);
        for (String mode : List.of("per_value", "per_record", "on_demand")) {
            GoldenTestSupport.assertStdoutAgainst(BASE.resolve("provenance_" + mode + "_default.out"),
                    a -> ProvenanceCost.run(a, dir), mode);
        }
        StdoutCapture.Result r = StdoutCapture.run(() -> ProvenanceCost.run(new String[] {}, dir));
        assertEquals(text("provenance_per_value_default.out"), r.stdout());
    }

    @Test
    void pcV03UnknownModePrintsAndReturnsOne() throws Exception {
        int[] code = {-1};
        GoldenTestSupport.assertStdoutAgainst(BASE.resolve("provenance_bogus.out"),
                a -> code[0] = ProvenanceCost.run(a, dir), "bogus", BASE.resolve("nacha_3.txt").toString());
        assertEquals(1, code[0]);
    }

    @Test
    void pcV04NoDetailRecordsAndNoQueries() throws Exception {
        GoldenTestSupport.assertStdoutAgainst(BASE.resolve("provenance_empty_0.out"),
                a -> ProvenanceCost.run(a, dir), "per_record", BASE.resolve("nacha_0.txt").toString(), "0");
    }

    @Test
    void pcV05NoDetailRecordsWithQueriesRaisesModByZero() throws Exception {
        StdoutCapture.Result r = StdoutCapture.run(() -> ProvenanceCost.run(
                new String[] {"per_record", BASE.resolve("nacha_0.txt").toString(), "5"}, dir));
        assertEquals(text("provenance_empty_5.out"), r.stdout());
        assertEquals("mod by zero", r.raised().getMessage());
    }

    @Test
    void pcV06MissingFileRaisesBeforeTheModeIsChecked() {
        StdoutCapture.Result r = StdoutCapture.run(() -> ProvenanceCost.run(new String[] {"bogus", "nofile.txt"}, dir));
        assertEquals("could not read file: nofile.txt (No such file or directory)", r.raised().getMessage());
        assertEquals("", r.stdout());
        StdoutCapture.Result d = StdoutCapture.run(() -> ProvenanceCost.run(new String[] {"per_value", "."}, dir));
        assertTrue(d.raised().getMessage().startsWith("could not read file: . ("));
    }

    @Test
    void pcR05QueriesAnswerTheSameLocationInEveryMode() {
        List<String> detail = List.of(MakeNacha.entry(0), MakeNacha.entry(1));
        List<Long> offsets = List.of(190L, 285L);
        var layout = ProvenanceCost.layout();
        var perValue = ProvenanceCost.buildPerValue(detail, offsets, layout);
        var perRecord = ProvenanceCost.buildPerRecord(detail, offsets, layout);
        var onDemand = ProvenanceCost.buildOnDemand(detail, offsets, layout);
        for (int r = 0; r < 2; r++) {
            for (int f = 0; f < layout.size(); f++) {
                var a = ProvenanceCost.queryPerValue(perValue, r, f, layout.size());
                var b = ProvenanceCost.queryPerRecord(perRecord, layout, r, f);
                var c = ProvenanceCost.queryOnDemand(onDemand, layout, r, f);
                assertEquals(a.byteOffset(), b.byteOffset());
                assertEquals(a.byteOffset(), c.byteOffset());
                assertEquals(a.raw(), c.raw());
                assertEquals(a.raw().trim(), b.raw());
                assertEquals(a.byteLength(), b.byteLength());
            }
        }
        // per_record's raw is the trimmed value: account_number field 4 (provenance_cost.bas:195)
        assertEquals("ACCT000000000", ProvenanceCost.queryPerRecord(perRecord, layout, 0, 4).raw());
        assertEquals("ACCT000000000    ", ProvenanceCost.queryOnDemand(onDemand, layout, 0, 4).raw());
        assertEquals(2, ProvenanceCost.mod(-7, 3));
        assertNull(null);
    }
}
