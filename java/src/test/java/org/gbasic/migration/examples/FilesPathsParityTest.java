package org.gbasic.migration.examples;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import org.gbasic.migration.runtime.GbDateTime;
import org.gbasic.migration.runtime.GbFs;
import org.gbasic.migration.runtime.GbFs.DirRef;
import org.gbasic.migration.runtime.GbFs.Entry;
import org.gbasic.migration.runtime.GbFs.FileRef;
import org.gbasic.migration.runtime.GoldenTestSupport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import static java.nio.file.StandardOpenOption.WRITE;
import static org.gbasic.migration.runtime.GbPrint.Missing.UNKNOWN;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FilesPathsParityTest {
    private static final String LOCK_CLEANUP = "examples/tmp_lock_cleanup_test.txt";
    private static final String LOCK_SCOPED = "examples/tmp_lock_test.txt";
    private static final String NAP_FIXTURE = "examples/nap_fs_fixture";
    private static final String PATH_PROBE = "examples/tmp_pathprobe";
    private static final String LIST_PROBE = "examples/money_cookbook";
    private static final String[] NAP_NAMES = {"empty.txt", "known.txt", "binary.bin", "large.txt",
        "dest.txt", "temp.txt", "newdest.txt", "name with spaces.txt", "greek_pi_π.txt", "greek_pi_π.tmp"};
    private static final String[] LINES_NAMES = {"tmp_read_lines_normal.txt", "tmp_read_lines_empty.txt",
        "tmp_read_lines_blank.txt", "tmp_read_lines_final.txt"};

    @TempDir Path base;

    // LC-V01–02: examples/lock_cleanup_test.gb:1-4.
    @Test
    void lockCleanupGoldenAndExitReleasesLock() throws Exception {
        Files.createDirectory(base.resolve("examples"));
        assertGolden("lock_cleanup_test.gb", LockCleanupTest::main);
        assertEquals(0, Files.size(base.resolve(LOCK_CLEANUP)));
        assertEquals("available", probeLock(base.resolve(LOCK_CLEANUP)));

        Files.writeString(base.resolve(LOCK_CLEANUP), "keep me");
        assertGolden("lock_cleanup_test.gb", LockCleanupTest::main);
        assertEquals("keep me", Files.readString(base.resolve(LOCK_CLEANUP)));
        assertEquals("available", probeLock(base.resolve(LOCK_CLEANUP)));
    }

    // LC-V03: examples/lock_cleanup_test.gb:3-4.
    @Test
    void lockCleanupPrintsAfterIgnoredAcquisitionFailure() throws Exception {
        String error = stderr(() -> assertGolden("lock_cleanup_test.gb", LockCleanupTest::main));
        assertTrue(error.contains("tmp_lock_cleanup_test.txt"), error);
        assertFalse(Files.exists(base.resolve(LOCK_CLEANUP)));
    }

    // LT-V01: examples/lock_test.gb:1-8.
    @Test
    void scopedLockGoldenOverFreshAndExistingFile() throws Exception {
        Files.createDirectory(base.resolve("examples"));
        for (boolean stale : List.of(false, true)) {
            if (stale) {
                Files.writeString(base.resolve(LOCK_SCOPED), "stale content should not appear anywhere");
            }
            assertGolden("lock_test.gb", LockTest::main);
            assertArrayEquals("locked write\nstill locked\n".getBytes(StandardCharsets.UTF_8),
                    Files.readAllBytes(base.resolve(LOCK_SCOPED)));
            assertEquals("available", probeLock(base.resolve(LOCK_SCOPED)));
        }
    }

    // LT-V01: examples/lock_test.gb:3-6, check exclusion after both writes.
    @Test
    void competingProcessCannotAcquireUntilScopeClosesEvenOnFailure() throws Exception {
        FileRef ref = new FileRef("lock.txt");
        assertThrows(ScopeFailure.class, () -> {
            try (GbFs.Lock lock = new GbFs(base).lock(ref)) {
                lock.write("a");
                lock.append("b");
                assertEquals("busy", probeLock(base.resolve(ref.path())));
                throw new ScopeFailure();
            }
        });
        assertEquals("available", probeLock(base.resolve(ref.path())));
        assertEquals("ab", Files.readString(base.resolve(ref.path())));
    }

    // LT-V02: examples/lock_test.gb:3-8.
    @Test
    void scopedLockFailureSkipsBodyAndReadStillFails() throws Exception {
        String error = stderr(() -> assertThrows(NoSuchFileException.class, () -> LockTest.run(base)));
        assertTrue(error.contains("tmp_lock_test.txt"), error);
        assertFalse(Files.exists(base.resolve(LOCK_SCOPED)));
    }

    // NF-V01: examples/nap_fs_test.gb:8-79.
    @Test
    void metadataGoldenCleansOnlyNamedFiles() throws IOException {
        Path fixture = Files.createDirectories(base.resolve(NAP_FIXTURE));
        Files.writeString(fixture.resolve("README.md"), "keep");
        for (boolean stale : List.of(false, true)) {
            if (stale) {
                for (String name : NAP_NAMES) {
                    Files.writeString(fixture.resolve(name), "stale");
                }
            }
            assertGolden("nap_fs_test.gb", NapFsTest::main);
            assertNames(fixture, List.of("README.md"));
        }
    }

    // NF-V02: examples/nap_fs_test.gb:21-34.
    @Test
    void missingMetadataFixtureParentIsNotCreated() {
        assertThrows(NoSuchFileException.class, () -> NapFsTest.run(base));
        assertFalse(Files.exists(base.resolve(NAP_FIXTURE)));
    }

    // NF-V03: examples/nap_fs_test.gb:33-67; tests/run_nap_fs.sh.
    @Test
    void metadataIsByteBasedAndMissingSourceCannotDamageDestination() throws IOException {
        GbFs fs = new GbFs(base);
        FileRef source = new FileRef("π source.bin");
        FileRef target = new FileRef("destination");
        assertTrue(fs.write(source, "a\0π"));
        assertTrue(fs.append(source, "\0z"));
        assertEquals(6, fs.fileSize(source));
        assertEquals("a\0π\0z", fs.read(source));
        Instant fractional = Instant.parse("2020-12-31T23:59:59.875Z");
        Files.setLastModifiedTime(base.resolve(source.path()), FileTime.from(fractional));
        assertEquals(GbDateTime.utc(Instant.parse("2020-12-31T23:59:59Z")), fs.fileModified(source));
        assertThrows(IOException.class, () -> fs.fileSize(new FileRef(".")));
        assertThrows(NoSuchFileException.class, () -> fs.fileModified(target));

        fs.write(target, "OLD");
        assertTrue(fs.atomicReplace(source, target));
        assertFalse(fs.exists(source));
        assertEquals("a\0π\0z", fs.read(target));
        assertThrows(NoSuchFileException.class, () -> fs.atomicReplace(source, target));
        assertEquals("a\0π\0z", fs.read(target));
    }

    // PB-V01–02: examples/path_builtins_test.bas:12-110.
    @Test
    void filesystemPathGoldenWithCleanAndStaleProbeTrees() throws IOException {
        Path listing = Files.createDirectories(base.resolve(LIST_PROBE));
        Files.writeString(listing.resolve("example.gbas"), "");
        Files.createDirectory(listing.resolve("sub"));
        assertGolden("path_builtins_test.bas", PathBuiltinsTest::main);
        assertFalse(Files.exists(base.resolve(PATH_PROBE)));

        Path stale = Files.createDirectories(base.resolve(PATH_PROBE + "/sub/nested"));
        Files.writeString(stale.resolve("old.txt"), "stale");
        assertGolden("path_builtins_test.bas", PathBuiltinsTest::main);
        assertFalse(Files.exists(base.resolve(PATH_PROBE)));

        Files.writeString(base.resolve(PATH_PROBE), "keep");
        assertThrows(FileAlreadyExistsException.class, () -> PathBuiltinsTest.run(base));
        assertEquals("keep", Files.readString(base.resolve(PATH_PROBE)));
    }

    // PB-V03: examples/path_builtins_test.bas:14-20,84-110.
    @Test
    void emptyListingIsReportedAsOneMismatch() throws IOException {
        Files.createDirectories(base.resolve(LIST_PROBE));
        Path golden = GbFs.defaultBase().resolve("examples/path_builtins_test.out");
        String expected = Files.readString(golden)
                .replace("ok   and the probe actually listed something",
                        "MISMATCH and the probe actually listed something: expected 'true', got 'false'")
                .replace("mismatches: 0", "mismatches: 1");
        Path alternate = Files.writeString(base.resolve("empty-listing.out"), expected);
        GoldenTestSupport.assertStdoutAgainst(alternate, args -> atBase(PathBuiltinsTest::main, args));
        assertFalse(Files.exists(base.resolve(PATH_PROBE)));
    }

    // PB-V04: examples/path_builtins_test.bas:42-46.
    @EnabledOnOs(OS.LINUX)
    @Test
    void absentDeviceCandidateUsesFallback() throws IOException {
        Files.createSymbolicLink(base.resolve("NUL"), Path.of("/dev/null"));
        assertEquals("other", PathBuiltinsTest.deviceType(new GbFs(base), "missing", "NUL"));
    }

    // PB-V05: examples/path_builtins_test.bas:49-66,78-100.
    @Test
    void listingSortsAndFiltersEntriesAndRefusesWrongTypesAndMissingDirectories() throws IOException {
        GbFs fs = new GbFs(base);
        assertEquals(List.of(), fs.list("."));
        DirRef folder = new DirRef("probe");
        assertTrue(fs.makeDir(folder));
        FileRef z = new FileRef("probe/z.txt");
        fs.write(z, "π");
        fs.makeDir("probe/a");
        assertEquals(List.of("a", "z.txt"), fs.list(folder).stream().map(Entry::name).toList());
        assertEquals(List.of(new Entry("z.txt", "probe/z.txt", "file", 2L, fs.fileModified(z), "z.txt")),
                fs.files("probe"));
        Entry dir = fs.folders(folder).get(0);
        assertEquals("folder", dir.type());
        assertEquals(UNKNOWN, dir.size());
        assertThrows(NoSuchFileException.class, () -> fs.list("missing"));
        for (Object wrongType : List.of(42, z)) {
            assertEquals("list expects a string or directory reference",
                    assertThrows(IllegalArgumentException.class, () -> fs.list(wrongType)).getMessage());
        }
    }

    // PB-V05: examples/path_builtins_test.bas:25-29,49-66 and builtin symlink semantics.
    @EnabledOnOs(OS.LINUX)
    @Test
    void canonicalizationFollowsLinksButTreeDeletionDoesNot() throws IOException {
        GbFs fs = new GbFs(base);
        Path target = Files.createDirectory(base.resolve("target"));
        Files.writeString(target.resolve("note.txt"), "keep");
        Files.createSymbolicLink(base.resolve("alias"), target);
        assertEquals(fs.realPath("target/note.txt"), fs.realPath("alias/note.txt"));
        assertThrows(IOException.class, () -> fs.deleteTree("alias"));
        fs.makeDir("probe");
        Files.createSymbolicLink(base.resolve("probe/live"), target);
        Files.createSymbolicLink(base.resolve("probe/dangling"), target.resolve("missing"));
        assertEquals(List.of(new Entry("dangling", "probe/dangling", "unknown", UNKNOWN, UNKNOWN, "dangling")),
                fs.files("probe"));
        assertEquals(List.of("live"), fs.folders("probe").stream().map(Entry::name).toList());
        assertThrows(IOException.class, () -> fs.deleteTree("target/note.txt"));
        assertTrue(fs.deleteTree("probe"));
        assertEquals("keep", Files.readString(target.resolve("note.txt")));
    }

    // PU-V01: examples/path_utilities_test.gb:1-27.
    @Test
    void lexicalPathUtilitiesGolden() throws IOException {
        GoldenTestSupport.assertStdout("examples/path_utilities_test.gb", PathUtilitiesTest::main);
    }

    // PU-V02: examples/path_utilities_test.gb:4-27 and src/eval.c:13828-13995.
    @Test
    void lexicalEdgeCasesDoNotDependOnFilesystem() {
        assertEquals("/x", GbFs.joinPath("", "/x"));
        assertEquals("a", GbFs.joinPath("a///", "///"));
        assertEquals("", GbFs.joinPath("", ""));
        assertEquals("", GbFs.fileName("/"));
        assertEquals("/", GbFs.directoryName("/x"));
        assertEquals("", GbFs.extension("a."));
        assertEquals("gz", GbFs.extension(".archive.gz"));
        assertThrows(IllegalArgumentException.class, () -> GbFs.joinPath("a\0b", "c"));
        assertThrows(IllegalArgumentException.class, () -> GbFs.joinPath("a", "b\0c"));
        assertThrows(IllegalArgumentException.class, () -> GbFs.fileName(42));
    }

    // RL-V01: examples/read_lines_test.gb:1-44.
    @Test
    void lineReadingGoldenCleansFreshAndPreexistingFixtures() throws IOException {
        Path parent = Files.createDirectory(base.resolve("examples"));
        for (boolean stale : List.of(false, true)) {
            if (stale) {
                for (String name : LINES_NAMES) {
                    Files.writeString(parent.resolve(name), "stale");
                }
            }
            assertGolden("read_lines_test.gb", ReadLinesTest::main);
            assertNames(parent, List.of());
        }
    }

    // RL-V02: examples/read_lines_test.gb:19-25.
    @Test
    void missingLineFixtureAndWriteParentRaise() {
        assertThrows(NoSuchFileException.class, () -> ReadLinesTest.run(base));
        assertThrows(NoSuchFileException.class, () -> new GbFs(base).readLines(new FileRef("missing")));
        assertFalse(Files.exists(base.resolve("examples")));
    }

    // RL-V03: examples/read_lines_test.gb:24-39 and src/eval.c:13452-13487.
    @Test
    void lineSplitterSkipsBomAndOnlyStripsTerminalCarriageReturns() throws Exception {
        GbFs fs = new GbFs(base);
        FileRef ref = new FileRef("line-fixture");
        String input = "\ufefffirst\r\nx\ry\0z\n\nlast\r";
        fs.write(ref, input);
        assertEquals(input, fs.read(ref));
        String warning = stderr(() -> assertEquals(List.of("first", "x\ry\0z", "", "last"), fs.readLines(ref)));
        assertTrue(warning.contains("it was skipped [2132]"), warning);
        fs.write(ref, "\n");
        assertEquals(List.of(""), fs.readLines(ref));
    }

    private void assertGolden(String filename, Consumer<String[]> main) throws IOException {
        GoldenTestSupport.assertStdout("examples/" + filename, args -> atBase(main, args));
    }

    private void atBase(Consumer<String[]> main, String[] args) {
        String original = System.getProperty("gbasic.repo.root");
        System.setProperty("gbasic.repo.root", base.toString());
        try {
            main.accept(args);
        } finally {
            System.setProperty("gbasic.repo.root", original);
        }
    }

    private static void assertNames(Path path, List<String> expected) throws IOException {
        try (var children = Files.list(path)) {
            assertEquals(expected, children.map(child -> child.getFileName().toString()).sorted().toList());
        }
    }

    private static String stderr(ThrowingAction action) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream old = System.err;
        try (PrintStream capture = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            System.setErr(capture);
            action.run();
        } finally {
            System.setErr(old);
        }
        return bytes.toString(StandardCharsets.UTF_8);
    }

    private static String probeLock(Path path) throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String classpath = Path.of(LockProbe.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                .toString();
        Process probe = new ProcessBuilder(java, "-cp", classpath, LockProbe.class.getName(), path.toString())
                .start();
        try {
            assertTrue(probe.waitFor(10, TimeUnit.SECONDS), "lock probe timed out");
            String output = new String(probe.getInputStream().readAllBytes(), StandardCharsets.UTF_8).strip();
            assertEquals(0, probe.exitValue(), new String(probe.getErrorStream().readAllBytes(), StandardCharsets.UTF_8));
            return output;
        } finally {
            probe.destroyForcibly();
        }
    }

    public static final class LockProbe {
        public static void main(String[] args) throws IOException {
            try (FileChannel channel = FileChannel.open(Path.of(args[0]), WRITE); var lock = channel.tryLock()) {
                System.out.println(lock == null ? "busy" : "available");
            }
        }
    }

    @FunctionalInterface
    private interface ThrowingAction {
        void run() throws Exception;
    }

    private static final class ScopeFailure extends RuntimeException {}
}
