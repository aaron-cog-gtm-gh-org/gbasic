package org.gbasic.migration.stdlib;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbDuration;
import org.gbasic.migration.runtime.GbError;
import org.gbasic.migration.runtime.GbNumber;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.gbasic.migration.runtime.GbPrint.Missing.NOTHING;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.gbasic.migration.runtime.GbValues.record;
import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class IntakeTest {
    private static final String SOURCE = "stdlib/intake.bas";
    private static final Instant NOW = Instant.parse("2026-03-08T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneId.of("America/New_York"));
    private static final GbDuration DAY = GbDuration.exactSeconds(86400);
    @TempDir Path root;
    private final List<String> warnings = new ArrayList<>();

    @Test void nativeGoldenIncludesJournalValueSemanticsAndDryRun() throws Exception {
        file("nested/one.csv", "record\n");
        Files.createSymbolicLink(root.resolve("gone.csv"), root.resolve("missing"));
        var ledger = open("content");
        var arrivals = Intake.arrived(ledger, root, "**/*.csv");
        var entry = arrivals.get(0);
        var taken = Intake.taken(ledger, entry, record("rows", 7));
        var archived = Intake.archive(taken, entry, record("to", root.resolve("archive"), "keep", DAY));
        var report = Intake.purge(archived, record("as_of", GbDateTime.utc(NOW.plusSeconds(172800))));
        Path golden = Path.of(Objects.requireNonNull(getClass().getResource("/intake.stdout")).toURI());
        GoldenTestSupport.assertStdoutAgainst(golden, args -> {
            System.out.println(arrivals.size());
            System.out.println(PersistJson.encode(record("relative", entry.get("relative"), "type", entry.get("type"),
                    "size", entry.get("size"), "identity", entry.get("identity"))));
            System.out.println(PersistJson.encode(List.of(Intake.countTaken(ledger), Intake.countTaken(taken), Intake.seen(taken, entry))));
            System.out.println(PersistJson.encode(List.of(report.get("dry_run"), report.get("considered"), report.get("due"),
                    report.get("purged"), report.get("bytes"))));
        });
        assertEquals(List.of("warning: intake: " + root.resolve("gone.csv")
                + " vanished during the scan -- skipped, not taken at stdlib/intake.bas:545:13 [2100]"), warnings);
        Intake.close(archived);
    }

    @Test void checksOptionsBeforeTouchingDiskAndReportsNativeRefusal() {
        refused(97, () -> openOpts("path"));
        refused(103, () -> openOpts(record("identtiy", "path")));
        refused(109, () -> openOpts(record()));
        var error = refused(120, () -> openOpts(record("identity", "bad", "ready", "renamed")));
        assertEquals("intake.open: identity must be one of path, stamp, content, path+content, not bad", error.getMessage());
        assertEquals(13, error.column());
        refused(138, () -> openOpts(record("identity", "path")));
        refused(156, () -> openOpts(opts("path", "bad")));
        refused(165, () -> openOpts(opts("path", record("mistyped", DAY))));
        refused(171, () -> openOpts(opts("path", record("stable_for", 1))));
        refused(178, () -> openOpts(opts("path", true)));
        assertFalse(Files.exists(root.resolve(".ledger.lock")));
    }

    @Test void snapshotRefusalsRebuildAndJournalReplay() throws IOException {
        Path snapshot = file(".ledger", "{");
        refused(219, () -> open("path"));
        var rebuilt = openOpts(record("identity", "path", "ready", "renamed", "rebuild", 1));
        assertEquals(0, Intake.countTaken(rebuilt));
        assertSame(NOTHING, Intake.entryFor(rebuilt, "absent"));
        Intake.close(rebuilt);
        assertEquals("{", Files.readString(snapshot));
        file(".ledger", "[]");
        refused(255, () -> open("path"));
        file(".ledger", "{\"version\":2,\"taken\":{}}");
        refused(260, () -> open("path"));
        file(".ledger", "{\"identity\":\"content\",\"taken\":{}}");
        refused(267, () -> open("path"));
        file(".ledger", "{\"taken\":{}}");
        file(".ledger.journal", "\n{\"id\":\"path:a\",\"at\":0,\"path\":\"a\",\"relative\":\"a\",\"size\":1,\"modified\":null,\"meta\":{}}\n");
        var replayed = open("path");
        assertEquals(1, replayed.replayed());
        assertEquals(UNKNOWN, ((Map<?, ?>) Intake.entryFor(replayed, "path:a")).get("modified"));
        Intake.close(replayed);
        assertFalse(Files.exists(root.resolve(".ledger.journal")));
        assertTrue(Files.readString(snapshot).contains("\"archived_at\":null"));
    }

    @Test void scanReadinessAndGlobUseUtcAndDoNotFollowDirectoryLinks() throws IOException {
        Path old = file("nested/old.csv", "a");
        Path fresh = file("new.csv", "b");
        file(".hidden/private.csv", "c");
        file("nested/.private.csv", "d");
        Files.createSymbolicLink(root.resolve("loop"), root);
        Files.setLastModifiedTime(old, FileTime.from(NOW.minusSeconds(86400)));
        Files.setLastModifiedTime(fresh, FileTime.from(NOW.minusSeconds(86399)));
        var stable = openOpts(opts("stamp", record("stable_for", DAY, "extra", true)));
        var entries = Intake.arrived(stable, root + "/", "**/[on]*.csv");
        assertEquals(List.of("nested/old.csv"), entries.stream().map(e -> e.get("relative")).toList());
        assertEquals("stamp:" + old + ":1:" + NOW.minusSeconds(86400).getEpochSecond(), entries.get(0).get("identity"));
        assertTrue(Intake.arrived(stable, root, "missing/*.csv").isEmpty());
        assertEquals(1003, assertThrows(GbError.class, () -> Intake.arrived(stable, root, "")).code());
        assertEquals(1003, assertThrows(GbError.class, () -> Intake.repeats(stable, root, "nested/../*.csv")).code());
        assertEquals(1004, assertThrows(GbError.class, () -> Intake.arrived(stable, root.resolve("missing"), "*")).code());
        Intake.close(stable);
        var sentinel = openOpts(opts("path", "sentinel"));
        assertTrue(Intake.arrived(sentinel, root, "**/*.csv").isEmpty());
        file("new.csv.done", "");
        assertEquals(List.of("new.csv"), Intake.arrived(sentinel, root, "**/*").stream().map(e -> e.get("relative")).toList());
        Intake.close(sentinel);
    }

    @Test void revisionsStayValuesAndDroppedReturnsReplayWithoutLoss() throws IOException {
        file("one.csv", "one");
        file("two.csv", "two");
        var empty = open("path");
        var entries = Intake.arrived(empty, root, "*.csv");
        assertFalse(Intake.seen(empty, record("path", root.resolve("one.csv").toString())));
        refused(558, () -> Intake.taken(empty, "one.csv", NOTHING));
        refused(566, () -> Intake.taken(empty, entries.get(0), List.of(DAY)));
        var first = Intake.taken(empty, entries.get(0), record("decimal", GbNumber.parse("0.100001")));
        Intake.taken(first, entries.get(1), NOTHING);
        Intake.taken(empty, entries.get(0), record("revision", 3));
        assertEquals(0, Intake.countTaken(empty));
        assertEquals(1, Intake.countTaken(first));
        assertEquals(3, Files.readAllLines(root.resolve(".ledger.journal")).size());
        assertFalse(Files.exists(root.resolve(".ledger")));
        Intake.close(empty);
        assertTrue(Files.exists(root.resolve(".ledger.journal")));
        var replayed = open("path");
        assertEquals(2, Intake.countTaken(replayed));
        assertEquals(3, replayed.replayed());
        assertTrue(Intake.arrived(replayed, root, "*.csv").isEmpty());
        assertTrue(Intake.repeats(replayed, root, "*.csv").isEmpty());
        assertTrue(PersistJson.encode(((Map<?, ?>) Intake.entryFor(replayed, entries.get(0).get("identity").toString()))
                .get("meta")).contains("\"revision\":3"));
        Files.createDirectory(root.resolve(".ledger"));
        assertThrows(GbError.class, () -> Intake.close(replayed));
        assertEquals(3, Files.readAllLines(root.resolve(".ledger.journal")).size());
        Files.delete(root.resolve(".ledger"));
        Intake.close(replayed);
        assertFalse(Files.exists(root.resolve(".ledger.journal")));
        var compacted = open("path");
        assertEquals(2, Intake.countTaken(compacted));
        assertEquals(0, compacted.replayed());
        Intake.close(compacted);
    }

    @Test void contentRepeatsAndHashBound() throws IOException {
        file("a.csv", "bytes");
        var bounded = openOpts(record("identity", "content", "ready", "renamed", "max_hash", 4));
        refused(392, () -> Intake.arrived(bounded, root, "*.csv"));
        Intake.close(bounded);
        var ledger = openOpts(record("identity", "content", "ready", "renamed", "max_hash", 5));
        var original = Intake.arrived(ledger, root, "*.csv").get(0);
        var taken = Intake.taken(ledger, original, NOTHING);
        file("b.csv", "bytes");
        assertTrue(Intake.arrived(taken, root, "*.csv").isEmpty());
        var repeat = Intake.repeats(taken, root, "*.csv").get(0);
        assertEquals("b.csv", repeat.get("relative"));
        assertFalse(repeat.containsKey("same_content"));
        refused(502, () -> Intake.setAside(original, record("to", root)));
        refused(509, () -> Intake.setAside(repeat, record()));
        refused(515, () -> Intake.setAside(repeat, record("to", root, "keep", DAY)));
        refused(523, () -> Intake.setAside(repeat, record("to", root, "on_collision", true)));
        file("aside/b.csv", "existing");
        refused(793, () -> Intake.setAside(repeat, record("to", root.resolve("aside"))));
        assertEquals(root.resolve("aside/b.csv").toString(), Intake.setAside(repeat,
                record("to", root.resolve("aside"), "on_collision", "replace")));
        assertEquals("bytes", Files.readString(root.resolve("aside/b.csv")));
        assertEquals(1, Intake.countTaken(taken));
        Intake.close(taken);
    }

    @Test void archivePathContentAndPurgeKeepTombstones() throws IOException {
        Path source = file("a.csv", "abc");
        file("b.csv", "abc");
        var ledger = open("path+content");
        var arrived = Intake.arrived(ledger, root, "*.csv");
        assertEquals(2, arrived.size());
        var a = arrived.get(0);
        String id = a.get("identity").toString();
        assertEquals("pathc:" + source, id);
        var arch = record("to", root.resolve("archive"), "keep", DAY);
        refused(649, () -> Intake.archive(ledger, a, ""));
        refused(656, () -> Intake.archive(ledger, a, record("collision", "replace")));
        refused(663, () -> Intake.archive(ledger, a, record("keep", DAY)));
        refused(670, () -> Intake.archive(ledger, a, record("to", root)));
        refused(678, () -> Intake.archive(ledger, a, record("to", root, "keep", 10)));
        refused(689, () -> Intake.archive(ledger, a, record("to", root, "keep", DAY, "on_collision", "skip")));
        refused(728, () -> Intake.archive(ledger, "", arch));
        refused(733, () -> Intake.archive(ledger, a, arch));
        var taken = Intake.taken(Intake.taken(ledger, a, record("rows", 3)), arrived.get(1), NOTHING);
        refused(859, () -> Intake.archive(taken, a, record("to", root.resolve("archive"),
                "keep", new GbDuration(0, 1, 0, 0, 0, 0, 0))));
        assertFalse(Files.exists(root.resolve("archive")));
        assertTrue(Intake.repeats(taken, root, "*.csv").isEmpty());
        Files.delete(source);
        refused(802, () -> Intake.archive(taken, a, arch));
        file("a.csv", "abc");
        Path target = file("archive/a.csv", "other");
        refused(793, () -> Intake.archive(taken, a, arch));
        var archived = Intake.archive(taken, a, record("to", root.resolve("archive"), "keep", DAY, "on_collision", "replace"));
        assertEquals("abc", Files.readString(target));
        assertFalse(Files.exists(source));
        refused(751, () -> Intake.archive(archived, a, arch));
        file("a.csv", "abc");
        assertEquals(true, Intake.repeats(archived, root, "*.csv").get(0).get("same_content"));
        file("a.csv", "def");
        assertEquals(false, Intake.repeats(archived, root, "*.csv").get(0).get("same_content"));
        refused(889, () -> Intake.purge(archived, 1));
        refused(895, () -> Intake.purge(archived, record("date", NOW)));
        refused(904, () -> Intake.purge(archived, record("dry_run", "false")));
        refused(915, () -> Intake.purge(archived, record("as_of", 1)));
        assertEquals(0, Intake.purge(archived).get("due"));
        var cutoff = GbDateTime.utc(NOW.plusSeconds(86400));
        var dry = Intake.purge(archived, record("as_of", cutoff));
        assertEquals(1, dry.get("due"));
        assertEquals(3L, dry.get("bytes"));
        assertSame(archived, dry.get("ledger"));
        assertTrue(Files.exists(target));
        Files.delete(target);
        var real = Intake.purge(archived, record("as_of", cutoff, "dry_run", false));
        assertEquals(1L, real.get("purged"));
        var purged = (Intake.Ledger) real.get("ledger");
        assertEquals(archived.replayed(), purged.replayed());
        assertEquals(2, Intake.countTaken(purged));
        var projected = (Map<?, ?>) Intake.entryFor(purged, id);
        assertEquals(DAY, projected.get("keep"));
        assertEquals(GbDateTime.utc(NOW), projected.get("purged"));
        assertEquals(Map.of(), projected.get("meta"));
        assertEquals(0, Intake.purge(purged, record("as_of", cutoff)).get("due"));
        assertTrue(Files.exists(root.resolve("b.csv")));
        Intake.close(archived);
        var reopened = open("path+content");
        assertEquals(GbDateTime.utc(NOW), ((Map<?, ?>) Intake.entryFor(reopened, id)).get("purged"));
        Intake.close(reopened);
    }

    @Test void secondJavaRunWaitsForFirstAndReplays() throws Exception {
        file("a.csv", "abc");
        var held = open("path");
        Intake.taken(held, Intake.arrived(held, root, "*.csv").get(0), NOTHING);
        var executor = Executors.newSingleThreadExecutor();
        try {
            var blocked = executor.submit(() -> open("path"));
            assertThrows(TimeoutException.class, () -> blocked.get(100, TimeUnit.MILLISECONDS));
            Intake.close(held);
            var next = blocked.get(5, TimeUnit.SECONDS);
            assertEquals(1, Intake.countTaken(next));
            Intake.close(next);
        } finally {
            Intake.close(held);
            executor.shutdownNow();
        }
    }

    @Test void crossFilesystemArchiveCopiesBeforeRemovingSource() throws IOException {
        Path sharedMemory = Path.of("/dev/shm");
        assumeTrue(Files.isDirectory(sharedMemory) && Files.isWritable(sharedMemory));
        assumeTrue(!Files.getFileStore(root).equals(Files.getFileStore(sharedMemory)));
        Path targetRoot = Files.createTempDirectory(sharedMemory, "gbasic-intake-test-");
        Path source = file("nested/a.csv", "three rows\n");
        Path target = targetRoot.resolve("nested/a.csv");
        var ledger = open("path");
        try {
            var entry = Intake.arrived(ledger, root, "**/*.csv").get(0);
            var taken = Intake.taken(ledger, entry, NOTHING);
            Intake.archive(taken, entry, record("to", targetRoot, "keep", DAY));
            assertFalse(Files.exists(source));
            assertEquals("three rows\n", Files.readString(target));
        } finally {
            Intake.close(ledger);
            Files.deleteIfExists(target);
            Files.deleteIfExists(target.getParent());
            Files.delete(targetRoot);
        }
    }

    private Intake.Ledger open(String identity) { return openOpts(opts(identity, "renamed")); }

    private Intake.Ledger openOpts(Object opts) {
        return Intake.open(root.resolve(".ledger"), opts, CLOCK, warnings::add);
    }

    private static Map<String, Object> opts(String identity, Object ready) {
        return record("identity", identity, "ready", ready);
    }

    private Path file(String relative, String value) throws IOException {
        Path file = root.resolve(relative);
        Files.createDirectories(file.getParent());
        return Files.writeString(file, value);
    }

    private static GbError refused(long line, org.junit.jupiter.api.function.Executable call) {
        GbError error = assertThrows(GbError.class, call);
        assertEquals(1004, error.code());
        assertEquals(SOURCE, error.source());
        assertEquals(line, error.line(), error::getMessage);
        assertEquals(0, error.getStackTrace().length);
        return error;
    }
}
