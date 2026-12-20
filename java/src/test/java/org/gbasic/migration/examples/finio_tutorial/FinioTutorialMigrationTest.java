package org.gbasic.migration.examples.finio_tutorial;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbPrint;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.stdlib.Finio;
import org.gbasic.migration.stdlib.FinioAll;
import org.gbasic.migration.stdlib.FinioNacha;
import org.gbasic.migration.stdlib.FinioWatch;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Golden, branch, refusal, and byte-fidelity tests for Wave 4 batch
 * {@code wave-4-04-finio-tutorial} (steps 01–05).
 */
class FinioTutorialMigrationTest {

    private static Path repoRoot() {
        return Path.of(System.getProperty("gbasic.repo.root"));
    }

    @Test
    void step01WhatArrivedMatchesTrackedGoldenAndEmptyStderr() throws IOException {
        assertEmptyStderr(() -> GoldenTestSupport.assertStdout(
                "examples/finio_tutorial/01_what_arrived.bas",
                Example01WhatArrived::main));
    }

    @Test
    void step02WhichOnesCanYouTrustMatchesTrackedGoldenAndEmptyStderr() throws IOException {
        assertEmptyStderr(() -> GoldenTestSupport.assertStdout(
                "examples/finio_tutorial/02_which_ones_can_you_trust.bas",
                Example02WhichOnesCanYouTrust::main));
    }

    @Test
    void step03FilesTheSpecDoesNotPermitMatchesTrackedGoldenAndEmptyStderr() throws IOException {
        assertEmptyStderr(() -> GoldenTestSupport.assertStdout(
                "examples/finio_tutorial/03_files_the_spec_does_not_permit.bas",
                Example03FilesTheSpecDoesNotPermit::main));
    }

    @Test
    void step04CountingWhatYouCannotExplainMatchesTrackedGoldenAndEmptyStderr() throws IOException {
        assertEmptyStderr(() -> GoldenTestSupport.assertStdout(
                "examples/finio_tutorial/04_counting_what_you_cannot_explain.bas",
                Example04CountingWhatYouCannotExplain::main));
    }

    @Test
    void step05SendingOneBackMatchesTrackedGoldenAndEmptyStderr() throws IOException {
        assertEmptyStderr(() -> GoldenTestSupport.assertStdout(
                "examples/finio_tutorial/05_sending_one_back.bas",
                Example05SendingOneBack::main));
    }

    @Test
    void step01SyntheticDirectoryAndMissingDirectoryRefusal(@TempDir Path tempDir) throws Exception {
        Path foreign = repoRoot().resolve("tests/finio/foreign");
        Files.copy(foreign.resolve("cor-example.ach"), tempDir.resolve("cor-example.ach"));
        Files.writeString(tempDir.resolve("README.txt"), "not a payment file\n", StandardCharsets.UTF_8);

        String out = captureStdout(() -> Example01WhatArrived.run(tempDir));
        assertTrue(out.contains("files examined: 2\n"));
        assertTrue(out.contains("  aba.nacha   1 files\n"));
        assertTrue(out.contains("  README.txt\n"));
        assertTrue(out.contains("ambiguous (two adapters both claim it): 0\n"));
        assertTrue(out.contains("unreadable:                             0\n"));

        Path missing = tempDir.resolve("does-not-exist");
        assertThrows(Finio.FileException.class, () -> Example01WhatArrived.run(missing));
    }

    @Test
    void step02SyntheticMixedCorpusCoversCleanDefectiveAndUnknownBranches(@TempDir Path tempDir) throws Exception {
        Path foreign = repoRoot().resolve("tests/finio/foreign");
        Files.copy(foreign.resolve("cor-example.ach"), tempDir.resolve("cor-example.ach"));
        Files.copy(foreign.resolve("ppd-debit.ach"), tempDir.resolve("ppd-debit.ach"));
        Files.writeString(tempDir.resolve("notes.txt"), "hello\n", StandardCharsets.UTF_8);

        String out = captureStdout(() -> Example02WhichOnesCanYouTrust.run(tempDir));
        assertTrue(out.contains("ok  cor-example.ach   10 records,  issues 0\n"));
        assertTrue(out.contains("    ppd-debit.ach   10 records,  issues 2\n"));
        assertFalse(out.contains("notes.txt"));
        assertTrue(out.contains("  record_length   2\n"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void step03UniformVsMixedLengthFlagsAndAxiom7UnknownField(@TempDir Path tempDir) throws Exception {
        Path foreign = repoRoot().resolve("tests/finio/foreign");
        Files.copy(foreign.resolve("cor-example.ach"), tempDir.resolve("cor-example.ach"));
        Files.copy(foreign.resolve("ppd-debit.ach"), tempDir.resolve("ppd-debit.ach"));

        String out = captureStdout(() -> Example03FilesTheSpecDoesNotPermit.run(
                tempDir, tempDir.resolve("ppd-debit.ach")));
        assertTrue(out.contains("   cor-example.ach   94 x10\n"));
        assertTrue(out.contains("-> ppd-debit.ach   75 x1, 94 x8, 55 x1\n"));
        assertTrue(out.contains("  reserved: unknown  unknown  (the record ends at byte 55, before this field begins)\n"));

        Finio.Document doc = Finio.readFile(FinioAll.registry(), foreign.resolve("ppd-debit.ach"), Map.of());
        Map<String, Object> fileControl = ((List<Map<String, Object>>) doc.records()).stream()
                .filter(r -> "file_control".equals(r.get("kind")))
                .findFirst()
                .orElseThrow();
        Map<String, Map<String, Object>> fields = (Map<String, Map<String, Object>>) fileControl.get("fields");
        assertEquals(8, fields.size());
        long okCount = fields.values().stream().filter(f -> "ok".equals(f.get("status"))).count();
        assertEquals(7, okCount);
        assertEquals("unknown", fields.get("reserved").get("status"));
        assertEquals(GbPrint.Missing.UNKNOWN, fields.get("reserved").get("value"));
    }

    @Test
    void step04CleanDropHasNoObservationsAndWatchRefusesOver64ByteDetail(@TempDir Path tempDir) throws Exception {
        Path foreign = repoRoot().resolve("tests/finio/foreign");
        Files.copy(foreign.resolve("cor-example.ach"), tempDir.resolve("cor-example.ach"));

        String out = captureStdout(() -> Example04CountingWhatYouCannotExplain.run(
                tempDir, "2026-09-16", "2027-10-01"));
        assertTrue(out.contains("what this adapter could not explain, across the whole drop:\n\n"));
        assertFalse(out.contains("aba.nacha  rank"));

        Map<String, Object> oversized = new LinkedHashMap<>();
        oversized.put("adapter", "aba.nacha");
        oversized.put("revision", "unresolved");
        oversized.put("kind", "unknown_code");
        oversized.put("detail", "x".repeat(65));
        oversized.put("where", "sample.ach");
        oversized.put("seen", "2026-09-16");
        GbError ex = assertThrows(
                GbError.class, () -> FinioWatch.observe(Map.of(), oversized));
        assertEquals(2000, ex.code());
        assertEquals("stdlib/finio_watch.bas", ex.source());
        assertEquals(163, ex.line());
        assertEquals(9, ex.column());
        assertTrue(ex.getMessage().contains("65 bytes"));
    }

    @Test
    @SuppressWarnings("unchecked")
    void step05ReemissionMatchesTrackedBytesAndEditMutatesOnlyRecord2LeavingOriginalUnchanged() throws Exception {
        Path payrollPath = repoRoot().resolve("tests/finio/nacha/payroll.ach");
        byte[] originalBytes = Files.readAllBytes(payrollPath);
        Finio.Registry reg = FinioAll.registry();
        Finio.Document doc = Finio.readFile(reg, payrollPath, Map.of());

        // Byte-exact re-emission against tracked input
        Finio.Raw reemitted = (Finio.Raw) FinioNacha.writeDoc(doc).get("text");
        assertArrayEquals(originalBytes, reemitted.bytes());

        // Edit record 2 individual_name without mutating original doc
        Finio.Document fixed = FinioNacha.setField(doc, 2, "individual_name", "ALICE MERCER-OKONJO   ");
        List<Map<String, Object>> origRecs = (List<Map<String, Object>>) doc.records();
        List<Map<String, Object>> fixedRecs = (List<Map<String, Object>>) fixed.records();
        assertEquals(origRecs.size(), fixedRecs.size());

        int changedIndex = -1;
        int changedCount = 0;
        for (int i = 0; i < origRecs.size(); i++) {
            Finio.Raw a = (Finio.Raw) origRecs.get(i).get("raw");
            Finio.Raw b = (Finio.Raw) fixedRecs.get(i).get("raw");
            if (!a.equals(b)) {
                changedCount++;
                changedIndex = i;
            }
        }
        assertEquals(1, changedCount);
        assertEquals(2, changedIndex);

        // Original doc and original file on disk remain byte-identical
        assertArrayEquals(originalBytes, ((Finio.Raw) FinioNacha.writeDoc(doc).get("text")).bytes());
        assertArrayEquals(originalBytes, Files.readAllBytes(payrollPath));

        // Edited re-emission has exact same length and differs from original
        Finio.Raw editedBytes = (Finio.Raw) FinioNacha.writeDoc(fixed).get("text");
        assertEquals(originalBytes.length, editedBytes.bytes().length);
        assertNotEquals(new Finio.Raw(originalBytes), editedBytes);

        // Wrong-width values (too short and too long) are refused and leave doc untouched
        IllegalArgumentException shortErr = assertThrows(IllegalArgumentException.class,
                () -> FinioNacha.setField(doc, 2, "individual_name", "ALICE MERCER"));
        assertEquals(
                "finio_nacha.set_field: 'individual_name' is 22 bytes and the value given is 12 -- pad or refuse, never truncate",
                shortErr.getMessage());
        IllegalArgumentException longErr = assertThrows(IllegalArgumentException.class,
                () -> FinioNacha.setField(doc, 2, "individual_name", "ALICE MERCER-OKONJO-XXX"));
        assertEquals(
                "finio_nacha.set_field: 'individual_name' is 22 bytes and the value given is 23 -- pad or refuse, never truncate",
                longErr.getMessage());
        assertArrayEquals(originalBytes, ((Finio.Raw) FinioNacha.writeDoc(doc).get("text")).bytes());
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static synchronized String captureStdout(ThrowingRunnable action) throws Exception {
        ByteArrayOutputStream outBytes = new ByteArrayOutputStream();
        PrintStream prevOut = System.out;
        try (PrintStream capture = new PrintStream(outBytes, true, StandardCharsets.UTF_8)) {
            System.setOut(capture);
            action.run();
        } finally {
            System.setOut(prevOut);
        }
        return outBytes.toString(StandardCharsets.UTF_8);
    }

    @FunctionalInterface
    private interface IoRunnable {
        void run() throws IOException;
    }

    private static synchronized void assertEmptyStderr(IoRunnable action) throws IOException {
        ByteArrayOutputStream errBytes = new ByteArrayOutputStream();
        PrintStream prevErr = System.err;
        try (PrintStream capture = new PrintStream(errBytes, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            action.run();
        } finally {
            System.setErr(prevErr);
        }
        assertEquals("", errBytes.toString(StandardCharsets.UTF_8));
    }
}
