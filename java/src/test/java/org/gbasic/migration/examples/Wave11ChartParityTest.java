package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.gbasic.migration.runtime.GbCodec;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.gbasic.migration.stdlib.Crypto;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class Wave11ChartParityTest {
    private static final Clock FIXED = Clock.fixed(Instant.ofEpochSecond(1_800_000_000L), ZoneOffset.UTC);

    @TempDir
    Path temp;

    @Test
    void chartBarV01ThroughV05() throws Exception {
        GoldenTestSupport.assertStdout("examples/chart_bar_test.bas", ChartBarTest::main);
    }

    @Test
    void chartExtraV01ThroughV04() throws Exception {
        GoldenTestSupport.assertStdout("examples/chart_extra_test.bas", ChartExtraTest::main);
    }

    @Test
    void chartV01ThroughV04() throws Exception {
        GoldenTestSupport.assertStdout("examples/chart_test.bas", ChartTest::main);
    }

    @Test
    void clauseV01ThroughV09() throws Exception {
        GoldenTestSupport.assertStdout("examples/clause_recognition_test.bas", ClauseRecognitionTest::main);
    }

    @Test
    void clauseV01FalseComparisons() {
        assertFalse(ClauseRecognitionTest.retCompare(2, 5));
        assertFalse(ClauseRecognitionTest.retCompare(5, 5));
        assertFalse(ClauseRecognitionTest.caseless("Joe Barnes", "joe"));
        assertFalse(ClauseRecognitionTest.wrap("x", "L,R", "T", "xLRT"));
    }

    @Test
    void composeV01ThroughV07() throws Exception {
        GoldenTestSupport.assertStdout("examples/crypto_compose_test.bas", args -> CryptoComposeTest.run(FIXED));
    }

    @Test
    void composeV06ExpiryAtAndAfterBoundary() {
        byte[] key = "topsecret".getBytes(StandardCharsets.UTF_8);
        long expiry = 4_000_000_000L;
        String token = Crypto.jwtEncode(Map.of("exp", expiry), key).orElseThrow();
        assertTrue(Crypto.jwtVerify(token, key, Clock.fixed(Instant.ofEpochSecond(expiry), ZoneOffset.UTC)).isPresent());
        assertTrue(Crypto.jwtVerify(token, key, Clock.fixed(Instant.ofEpochSecond(expiry + 1), ZoneOffset.UTC)).isEmpty());
    }

    @Test
    void hostileV01ThroughV03() throws Exception {
        GoldenTestSupport.assertStdout("examples/crypto_json_hostile_test.bas", CryptoJsonHostileTest::main);
    }

    @Test
    void hostileV01UnexpectedAcceptanceIsCountedAndPrinted() throws Exception {
        Path control = temp.resolve("escaped.out");
        Files.writeString(control, "ESCAPED: { -> {\"a\":1}\n"
                + Files.readString(repo().resolve("examples/crypto_json_hostile_test.out"))
                .replace("escaped: 0", "escaped: 1"));
        GoldenTestSupport.assertStdoutAgainst(control, args -> CryptoJsonHostileTest.run(
                input -> input.equals("{") ? Optional.of(Map.of("a", 1)) : Crypto.jsonDecode(input)));
    }

    @Test
    void filetreeV01ThroughV04() throws Exception {
        Path root = temp.resolve("tree");
        var capture = new Capture();
        GoldenTestSupport.assertStdout("examples/filetree_test.bas", args ->
                assertEquals(0, FiletreeTest.run(root.toString(), System.out, capture.err())));
        assertEquals("", capture.stderr());
        assertEquals("a", Files.readString(root.resolve("a.txt")));
        assertEquals("b", Files.readString(root.resolve("src/b.txt")));
        assertEquals("c", Files.readString(root.resolve("src/inner/c.txt")));
    }

    @Test
    void filetreeSetupFailureHasNoListing() throws Exception {
        Files.writeString(temp.resolve("src"), "not a directory");
        var capture = new Capture();
        assertEquals(1, FiletreeTest.run(temp.toString(), capture.out(), capture.err()));
        assertEquals("", capture.stdout());
        assertEquals("runtime error at examples/../stdlib/persist.bas:44:9: could not create directory: "
                + temp.resolve("src") + " exists and is not a directory\n", capture.stderr());
    }

    @Test
    void persistV01V04V05StatusAndRetention() throws Exception {
        assertPersistMode("status");
        assertEquals("{\"schema_version\":1,\"name\":\"ws\",\"n\":42}", Files.readString(temp.resolve("good.json")));
        assertEquals("{ this is not json ]", Files.readString(temp.resolve("c1.json")));
        assertEquals("{\"a\":1", Files.readString(temp.resolve("c2.json")));
        assertEquals(0, Files.size(temp.resolve("c3.json")));
        assertEquals("{\"a\":\"unterminated}", Files.readString(temp.resolve("c4.json")));
        assertEquals("{\"a\":1}trailing", Files.readString(temp.resolve("c5.json")));
        assertFalse(Files.exists(temp.resolve("good.json.tmp")));
    }

    @Test
    void persistV02SetupDefaultsAndUnknownMode() {
        Path defaultDir = temp.resolve("created");
        var capture = new Capture();
        assertEquals(0, PersistStoreTest.run(new String[0], defaultDir.toString(), capture.out(), capture.err(), FIXED));
        assertTrue(Files.isDirectory(defaultDir));
        String[] args = {"other", temp.resolve("override").toString(), "ignored"};
        assertEquals(0, PersistStoreTest.run(args, defaultDir.toString(), capture.out(), capture.err(), FIXED));
        assertTrue(Files.isDirectory(temp.resolve("override")));
        assertEquals("", capture.stdout());
        assertEquals("", capture.stderr());
    }

    @Test
    void persistV06V07ReadsDialectButWritesStrictJson() throws Exception {
        assertPersistMode("dialect");
        assertEquals("{\"a\":null,\"b\":1}", Files.readString(temp.resolve("d4.json")));
        assertEquals("{\"a\":unknown}", Files.readString(temp.resolve("d2.json")));
    }

    @Test
    void persistV08Roundtrip() throws Exception {
        assertPersistMode("roundtrip");
        assertEquals("{\"schema_version\":1,\"unicode\":\"héllo → wörld ✓\",\"escaped\":\"q\\\" b\\\\ n\\n t\\t\"}",
                Files.readString(temp.resolve("rt3.json")));
    }

    @Test
    void persistV09V10LargeStore() throws Exception {
        assertPersistMode("speed");
        assertTrue(Files.size(temp.resolve("big.json")) > 100_000);
        var index = (Map<?, ?>) GbCodec.decode(Files.readString(temp.resolve("big.json")));
        var rows = (List<?>) index.get("results");
        assertEquals(240, rows.size());
        assertEquals("res-239", ((Map<?, ?>) rows.get(239)).get("result_id"));
        assertEquals("sec-12", ((Map<?, ?>) rows.get(239)).get("section_id"));
    }

    @Test
    void persistDirectoryFailurePrintsLocatedErrorAndExitsOne() throws Exception {
        Path blocker = Files.writeString(temp.resolve("blocker"), "not a directory");
        var capture = new Capture();
        assertEquals(1, runPersist("status", blocker, capture));
        assertEquals("", capture.stdout());
        assertEquals("runtime error at examples/../stdlib/persist.bas:44:9: could not create directory: "
                + blocker + " exists and is not a directory\n", capture.stderr());
    }

    @Test
    void persistDirectWriteFailurePrintsNativeTraceAndStops() throws Exception {
        Files.createDirectory(temp.resolve("c1.json"));
        var capture = new Capture();
        assertEquals(1, runPersist("status", temp, capture));
        assertTrue(capture.stdout().endsWith("-- corrupt: every way a store file can be broken\n"));
        assertEquals("runtime error at examples/persist_store_test.bas:30:3: could not write file: "
                + temp.resolve("c1.json") + " (Is a directory)\n"
                + "  in put  examples/persist_store_test.bas:30:3\n"
                + "  in main  examples/persist_store_test.bas:57:5\n", capture.stderr());
        assertFalse(Files.exists(temp.resolve("c2.json")));
    }

    @Test
    void persistAtomicWriteRefusesDirectoryAtScratchPath() throws Exception {
        Path scratch = Files.createDirectory(temp.resolve("good.json.tmp"));
        var capture = new Capture();
        assertEquals(1, runPersist("status", temp, capture));
        assertEquals("runtime error at examples/../stdlib/persist.bas:59:9: could not write file: "
                + scratch + " (Is a directory)\n", capture.stderr());
    }

    @Test
    void persistAtomicReplaceRefusesDirectoryAtDestination() throws Exception {
        Path target = Files.createDirectory(temp.resolve("good.json"));
        Path scratch = temp.resolve("good.json.tmp");
        var capture = new Capture();
        assertEquals(1, runPersist("status", temp, capture));
        assertEquals("runtime error at examples/../stdlib/persist.bas:61:9: could not atomically replace file: "
                + scratch + " -> " + target + " (Is a directory)\n", capture.stderr());
        assertEquals("{\"schema_version\":1,\"name\":\"ws\",\"n\":42}", Files.readString(scratch));
    }

    @Test
    void persistSeededBomReportsLocatedWarningAndContinues() throws Exception {
        Files.writeString(temp.resolve("absent.json"), "\uFEFF{\"a\":1}");
        var capture = new Capture();
        assertEquals(0, runPersist("status", temp, capture));
        assertTrue(capture.stdout().contains("no file         status=loaded value={\"a\":1}\n"));
        assertEquals("warning: try_decode: the text begins with a UTF-8 byte-order mark (EF BB BF, written by Windows tools "
                + "before the first character); it was skipped at examples/../stdlib/persist.bas:129:9 [2132]\n",
                capture.stderr());
    }

    private void assertPersistMode(String mode) throws Exception {
        var capture = new Capture();
        assertEquals(0, runPersist(mode, temp, capture));
        assertEquals("", capture.stderr());
        assertArrayEquals(Files.readAllBytes(repo().resolve("tests/persist/" + mode + ".out")), capture.stdout.toByteArray());
    }

    private static int runPersist(String mode, Path directory, Capture capture) {
        return PersistStoreTest.run(new String[]{mode, directory.toString()}, "unused", capture.out(), capture.err(), FIXED);
    }

    private static Path repo() {
        return Path.of(System.getProperty("gbasic.repo.root"));
    }

    private static final class Capture {
        private final ByteArrayOutputStream stdout = new ByteArrayOutputStream();
        private final ByteArrayOutputStream stderr = new ByteArrayOutputStream();

        private PrintStream out() { return new PrintStream(stdout, true, StandardCharsets.UTF_8); }
        private PrintStream err() { return new PrintStream(stderr, true, StandardCharsets.UTF_8); }
        private String stdout() { return stdout.toString(StandardCharsets.UTF_8); }
        private String stderr() { return stderr.toString(StandardCharsets.UTF_8); }
    }
}
